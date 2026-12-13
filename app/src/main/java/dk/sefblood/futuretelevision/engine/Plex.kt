package dk.sefblood.futuretelevision.engine

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.UUID

data class PlexSection(val key: String, val title: String, val type: String)

data class PlexMeta(
    val rk: String, val type: String, val title: String, val sub: String, val year: Int?,
    val thumb: String?, val summary: String, val offset: Long, val duration: Long,
    val genres: List<String>, val watched: Boolean = false,
)

data class PlexLib(
    val server: String, val base: String, val token: String,
    val sections: List<PlexSection>, val items: Map<String, List<PlexMeta>>,
    val collections: List<PlexMeta>, val onDeck: List<PlexMeta>, val recent: List<PlexMeta>,
) {
    fun poster(thumb: String?, w: Int = 300, h: Int = 450): String? = thumb?.let {
        "$base/photo/:/transcode?width=$w&height=$h&minSize=1&upscale=1&url=${enc(it)}&X-Plex-Token=$token"
    }
    val movies: List<PlexMeta> get() = sections.filter { it.type == "movie" }.flatMap { items[it.key].orEmpty() }
    fun find(rk: String) = (onDeck + recent + collections + items.values.flatten()).firstOrNull { it.rk == rk }
}

private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

/** The user's Plex sign-in, kept only in HORIZON's private preferences on this TV. */
data class PlexAccount(val clientId: String, val userToken: String?, val base: String?, val serverToken: String?, val serverName: String?) {
    val linked get() = base != null && serverToken != null

    companion object {
        fun load(ctx: Context): PlexAccount {
            val p = ctx.getSharedPreferences("ft", Context.MODE_PRIVATE)
            val cid = p.getString("plex_cid", null) ?: UUID.randomUUID().toString().also { p.edit().putString("plex_cid", it).apply() }
            return PlexAccount(cid, p.getString("plex_user", null), p.getString("plex_base", null), p.getString("plex_tok", null), p.getString("plex_name", null))
        }
        fun save(ctx: Context, a: PlexAccount) {
            ctx.getSharedPreferences("ft", Context.MODE_PRIVATE).edit()
                .putString("plex_user", a.userToken).putString("plex_base", a.base).putString("plex_tok", a.serverToken).putString("plex_name", a.serverName).apply()
        }
        fun forget(ctx: Context) {
            ctx.getSharedPreferences("ft", Context.MODE_PRIVATE).edit().remove("plex_user").remove("plex_base").remove("plex_tok").remove("plex_name").apply()
        }
    }
}

/** Plex APIs used: plex.tv PIN linking, plex.tv resources, and the Media Server library/timeline endpoints. */
object Plex {
    const val PRODUCT = "Future Television"

    fun headers(cid: String, token: String? = null) = buildMap {
        put("Accept", "application/json"); put("X-Plex-Product", PRODUCT); put("X-Plex-Client-Identifier", cid)
        put("X-Plex-Platform", "Android"); put("X-Plex-Device-Name", "HORIZON (Android TV)")
        if (token != null) put("X-Plex-Token", token)
    }

    /** Step 1: a 4-character code the user types at plex.tv/link. Returns (pinId, code). */
    fun createPin(cid: String): Pair<Long, String> {
        val o = JSONObject(Http.request("https://plex.tv/api/v2/pins?strong=false", headers(cid), "POST"))
        return o.getLong("id") to o.getString("code")
    }

    /** Step 2: poll until the user has linked; returns the user token or null. */
    fun checkPin(cid: String, id: Long): String? = PlexParse.authToken(Http.request("https://plex.tv/api/v2/pins/$id", headers(cid)))

    /** Step 3: find an owned server and a connection that answers from this TV (local first). */
    fun findServer(cid: String, userToken: String): Triple<String, String, String>? {
        val servers = PlexParse.servers(Http.request("https://plex.tv/api/v2/resources?includeHttps=1&includeRelay=0", headers(cid, userToken)))
        for ((name, token, uris) in servers) for (u in uris) {
            try { Http.request("$u/identity", headers(cid, token), connectMs = 2500, readMs = 3000); return Triple(name, u, token) } catch (e: Exception) { /* next */ }
        }
        return null
    }

    fun library(base: String, token: String, cid: String, name: String): PlexLib {
        val h = headers(cid, token)
        fun get(path: String) = Http.request(base + path + (if ('?' in path) "&" else "?") + "X-Plex-Token=$token", h, maxBytes = 8_000_000)
        val sections = PlexParse.sections(get("/library/sections")).filter { it.type == "movie" || it.type == "show" }
        val items = sections.associate { s -> s.key to runCatching { PlexParse.metas(get("/library/sections/${s.key}/all?sort=titleSort&X-Plex-Container-Start=0&X-Plex-Container-Size=400")) }.getOrDefault(emptyList()) }
        val cols = sections.flatMap { s -> runCatching { PlexParse.metas(get("/library/sections/${s.key}/collections")) }.getOrDefault(emptyList()) }
        val deck = runCatching { PlexParse.metas(get("/library/onDeck")) }.getOrDefault(emptyList())
        val recent = runCatching { PlexParse.metas(get("/library/recentlyAdded?X-Plex-Container-Start=0&X-Plex-Container-Size=24")) }.getOrDefault(emptyList())
        return PlexLib(name, base, token, sections, items, cols, deck.take(16), recent.take(24))
    }

    /** Resolves what to play for a ratingKey: a movie/episode itself, or the next episode of a show. Returns (rk, partKey, offset, title). */
    fun resolve(base: String, token: String, cid: String, rk: String): PlayTarget? {
        val h = headers(cid, token)
        var m: PlayTarget = PlexParse.metaFull(Http.request("$base/library/metadata/$rk?X-Plex-Token=$token", h)) ?: return null
        if (m.type == "show" || m.type == "season" || m.type == "collection") {
            val path = if (m.type == "collection") "/library/collections/$rk/children" else "/library/metadata/$rk/allLeaves"
            val leaves = PlexParse.fullList(Http.request("$base$path?X-Plex-Token=$token", h, maxBytes = 6_000_000))
            m = leaves.firstOrNull { it.offset > 0 } ?: leaves.firstOrNull { !it.watched } ?: leaves.firstOrNull() ?: return null
        }
        return m
    }

    fun directUrl(base: String, token: String, part: String) = "$base$part?X-Plex-Token=$token"

    fun transcodeUrl(base: String, token: String, cid: String, rk: String, offsetMs: Long, session: String) =
        "$base/video/:/transcode/universal/start.m3u8?path=${enc("/library/metadata/$rk")}&mediaIndex=0&partIndex=0&protocol=hls" +
            "&fastSeek=1&directPlay=0&directStream=1&subtitleSize=100&audioBoost=100&offset=${offsetMs / 1000}&session=$session" +
            "&X-Plex-Session-Identifier=$session&X-Plex-Client-Identifier=$cid&X-Plex-Product=${enc(PRODUCT)}&X-Plex-Platform=Android&X-Plex-Token=$token"

    /** Reports progress so Plex keeps "Continue Watching" in sync. */
    fun timelineUrl(base: String, token: String, cid: String, rk: String, state: String, timeMs: Long, durMs: Long) =
        "$base/:/timeline?ratingKey=$rk&key=${enc("/library/metadata/$rk")}&state=$state&time=$timeMs&duration=$durMs" +
            "&X-Plex-Client-Identifier=$cid&X-Plex-Product=${enc(PRODUCT)}&X-Plex-Token=$token"
}

data class PlayTarget(val rk: String, val title: String, val part: String?, val offset: Long, val duration: Long, val type: String, val watched: Boolean)

/** Pure JSON parsing (unit-tested). */
object PlexParse {
    /** JSON null must not become the string "null" (that was a real bug found on the TV). */
    fun authToken(json: String): String? {
        val o = JSONObject(json)
        return if (o.isNull("authToken")) null else o.optString("authToken").ifBlank { null }
    }

    private fun container(json: String) = JSONObject(json).getJSONObject("MediaContainer")

    fun sections(json: String): List<PlexSection> {
        val a = container(json).optJSONArray("Directory") ?: return emptyList()
        return (0 until a.length()).map { a.getJSONObject(it) }.map { PlexSection(it.optString("key"), it.optString("title"), it.optString("type")) }
    }

    fun meta(o: JSONObject): PlexMeta {
        val type = o.optString("type")
        val gp = o.optString("grandparentTitle")
        val title = if (type == "episode" && gp.isNotBlank()) gp else o.optString("title")
        val sub = when (type) {
            "episode" -> "S${o.optInt("parentIndex")} · E${o.optInt("index")} · ${o.optString("title")}"
            "show" -> "${o.optInt("childCount")} seasons"
            "collection" -> "${o.optInt("childCount")} titles"
            else -> o.optInt("year").takeIf { it > 0 }?.toString() ?: ""
        }
        val g = o.optJSONArray("Genre")
        val genres = if (g == null) emptyList() else (0 until g.length()).map { g.getJSONObject(it).optString("tag") }
        val thumb = (if (type == "episode") o.optString("grandparentThumb") else o.optString("thumb")).ifBlank { null }
        return PlexMeta(o.optString("ratingKey"), type, title, sub, o.optInt("year").takeIf { it > 0 }, thumb, o.optString("summary"),
            o.optLong("viewOffset"), o.optLong("duration"), genres, o.optInt("viewCount") > 0 || (o.has("leafCount") && o.optInt("viewedLeafCount") >= o.optInt("leafCount")))
    }

    fun metas(json: String): List<PlexMeta> {
        val a = container(json).optJSONArray("Metadata") ?: return emptyList()
        return (0 until a.length()).map { meta(a.getJSONObject(it)) }
    }

    private fun target(o: JSONObject): PlayTarget {
        val part = o.optJSONArray("Media")?.optJSONObject(0)?.optJSONArray("Part")?.optJSONObject(0)?.optString("key")?.ifBlank { null }
        val m = meta(o)
        val title = if (m.type == "episode") "${m.title} · ${m.sub}" else m.title
        return PlayTarget(m.rk, title, part, m.offset, m.duration, m.type, m.watched)
    }

    fun metaFull(json: String): PlayTarget? = container(json).optJSONArray("Metadata")?.optJSONObject(0)?.let(::target)

    fun fullList(json: String): List<PlayTarget> {
        val a = container(json).optJSONArray("Metadata") ?: return emptyList()
        return (0 until a.length()).map { target(a.getJSONObject(it)) }
    }

    /** plex.tv resources → (name, accessToken, uris ordered: local non-relay first). */
    fun servers(json: String): List<Triple<String, String, List<String>>> {
        val a = JSONArray(json)
        return (0 until a.length()).map { a.getJSONObject(it) }.filter { it.optString("provides").contains("server") }
            .sortedByDescending { it.optBoolean("owned") }
            .map { s ->
                val c = s.optJSONArray("connections") ?: JSONArray()
                val conns = (0 until c.length()).map { c.getJSONObject(it) }.filter { !it.optBoolean("relay") }
                    .sortedWith(compareByDescending<JSONObject> { it.optBoolean("local") }.thenBy { it.optString("protocol") != "http" })
                Triple(s.optString("name"), s.optString("accessToken"), conns.map { it.optString("uri") }.filter { it.isNotBlank() })
            }
    }
}
