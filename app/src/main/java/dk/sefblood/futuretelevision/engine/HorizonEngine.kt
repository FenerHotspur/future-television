package dk.sefblood.futuretelevision.engine

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.Build
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * The HORIZON engine: every source is loaded independently and guarded.
 * A failing source becomes a status line; it can never take HORIZON down.
 */
class HorizonEngine(context: Context) {
    private val ctx = context.applicationContext ?: context

    val dir: File get() = ctx.getExternalFilesDir(null) ?: ctx.filesDir
    val configFile: File get() = File(dir, "horizon.txt")

    suspend fun load(): EngineData = withContext(Dispatchers.IO) {
        val st = ArrayList<SourceStatus>()
        fun <T> guard(id: String, name: String, block: () -> T): T? = try { block() } catch (t: Throwable) {
            Log.w("FT_ENGINE", "$id failed", t); st += SourceStatus(id, name, Avail.ERROR, t.javaClass.simpleName); null
        }

        val cfg = guard("config", "Config file") {
            if (!configFile.exists()) { dir.mkdirs(); configFile.writeText(ConfigParser.TEMPLATE) }
            File(dir, "live").mkdirs()
            ConfigParser.parse(configFile.readText())
        } ?: HorizonConfig()

        val apps = guard("apps", "Installed apps") { queryApps() } ?: emptyList()
        fun has(p: List<String>) = p.firstOrNull { pk -> apps.any { it.pkg == pk } }
        for (a in Catalog.streaming) {
            st += if (has(a.pkgs) != null) SourceStatus(a.name.lowercase(), a.name, Avail.READY, "Installed · opens the app")
            else SourceStatus(a.name.lowercase(), a.name, Avail.NOT_INSTALLED, "Not installed on this TV")
        }

        val holteInstalled = apps.any { it.pkg == Catalog.HOLTE }
        val holte = if (!holteInstalled) {
            st += SourceStatus("holte", "Holte Station", Avail.NOT_INSTALLED, "Not installed on this TV"); null
        } else guard("holte", "Holte Station") { HolteClient.state() }.also {
            st += if (it != null) SourceStatus("holte", "Holte Station", Avail.READY, if (it.on) "On air · ${it.name ?: it.no}" else "Running · TV off")
            else SourceStatus("holte", "Holte Station", Avail.UNREACHABLE, "Installed · opens at its last channel")
        }

        // Live TV: local playlists in live/, URLs and Xtream accounts from horizon.txt.
        val channels = ArrayList<Channel>()
        guard("live-local", "Local playlists") {
            File(dir, "live").listFiles { f -> f.name.endsWith(".m3u", true) || f.name.endsWith(".m3u8", true) }
                ?.forEach { channels += M3u.parse(it.readText()) }
        }
        (cfg.m3u + cfg.xtream.map { it.m3uUrl }).forEachIndexed { i, url ->
            guard("m3u$i", "Playlist ${i + 1}") { channels += M3u.parse(fetch(url, 6_000_000)) }
        }
        st += if (channels.isNotEmpty()) SourceStatus("live", "Live TV playlists", Avail.READY, "${channels.size} channels")
        else SourceStatus("live", "Live TV playlists", Avail.NOT_CONFIGURED, "Add m3u / xtream to horizon.txt")

        val now = System.currentTimeMillis()
        val epg = ArrayList<Programme>()
        (cfg.xmltv + cfg.xtream.map { it.xmltvUrl }).forEachIndexed { i, url ->
            guard("epg$i", "Programme guide ${i + 1}") { epg += Xmltv.parse(fetch(url, 8_000_000), now - 3_600_000, now + 6 * 3_600_000) }
        }
        if (cfg.xmltv.isNotEmpty() || cfg.xtream.isNotEmpty()) st += SourceStatus("epg", "Programme guide", if (epg.isEmpty()) Avail.UNREACHABLE else Avail.READY, "${epg.size} programmes")

        val resume = ArrayList<ServerItem>(); val recent = ArrayList<ServerItem>()
        // Plex: linked account (plex.tv PIN) first, else a manual "plex <url> <token>" line.
        val acct = PlexAccount.load(ctx)
        val plexSrc = when {
            acct.linked -> Triple(acct.serverName ?: "Plex", acct.base!!, acct.serverToken!!)
            cfg.plex != null -> Triple("Plex", cfg.plex.url, cfg.plex.token)
            else -> null
        }
        val plex = plexSrc?.let { (n, b, t) -> guard("plex-api", "Plex server") { Plex.library(b, t, acct.clientId, n) } }
        if (plex != null) {
            st += SourceStatus("plex-api", "Plex · ${plex.server}", Avail.READY, "${plex.items.values.sumOf { it.size }} titles · ${plex.onDeck.size} on deck")
            resume += plex.onDeck.map { ServerItem("Plex", "plex:${it.rk}", it.title, it.sub, it.rk) }
            recent += plex.recent.map { ServerItem("Plex", "plex:${it.rk}", it.title, it.sub, it.rk) }
        } else if (plexSrc == null) st += SourceStatus("plex-api", "Plex server", Avail.NOT_CONFIGURED, "Open PLEX and link with a code")
        cfg.jellyfin?.let { j ->
            val ok = guard("jelly-api", "Jellyfin server") {
                val r = JSONObject(fetch("${j.url}/Users/${j.user}/Items/Resume?api_key=${j.token}&Limit=12", 2_000_000)).optJSONArray("Items")
                resume += jellyItems(r)
                recent += jellyItems(JSONArray(fetch("${j.url}/Users/${j.user}/Items/Latest?api_key=${j.token}&Limit=12", 2_000_000)))
            }
            if (ok != null) st += SourceStatus("jelly-api", "Jellyfin server", Avail.READY, "Connected")
        } ?: run { st += SourceStatus("jelly-api", "Jellyfin server", Avail.NOT_CONFIGURED, "Add jellyfin <url> <key> <user>") }

        EngineData(st, apps, holteInstalled, holte, channels, epg, resume, recent, cfg, configFile.absolutePath, plex, loaded = true)
    }

    private fun jellyItems(a: JSONArray?): List<ServerItem> {
        a ?: return emptyList()
        return (0 until minOf(a.length(), 12)).map { i ->
            val o = a.getJSONObject(i)
            val series = o.optString("SeriesName")
            ServerItem("Jellyfin", "jf:" + o.optString("Id"), series.ifBlank { o.optString("Name") }, if (series.isNotBlank()) o.optString("Name") else o.optString("ProductionYear"))
        }
    }

    private fun queryApps(): List<AppInfo> {
        val pm = ctx.packageManager
        val out = LinkedHashMap<String, AppInfo>()
        for (cat in listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)) {
            pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(cat), 0).forEach { ri ->
                val ai = ri.activityInfo.applicationInfo
                val game = (Build.VERSION.SDK_INT >= 26 && ai.category == ApplicationInfo.CATEGORY_GAME) ||
                    (ai.flags and ApplicationInfo.FLAG_IS_GAME != 0)
                if (ai.packageName != ctx.packageName && ai.packageName !in out)
                    out[ai.packageName] = AppInfo(ai.packageName, ri.loadLabel(pm).toString(), game)
            }
        }
        return out.values.toList()
    }

    companion object {
        fun fetch(url: String, maxBytes: Int, connectMs: Int = 4000, readMs: Int = 8000): String {
            val c = URL(url).openConnection() as HttpURLConnection
            c.connectTimeout = connectMs; c.readTimeout = readMs
            c.setRequestProperty("Accept", "*/*")
            try {
                if (c.responseCode !in 200..299) throw java.io.IOException("HTTP ${c.responseCode}")
                c.inputStream.use { s ->
                    val buf = java.io.ByteArrayOutputStream(); val b = ByteArray(16384); var n: Int
                    while (s.read(b).also { n = it } > 0) { buf.write(b, 0, n); if (buf.size() > maxBytes) break }
                    return buf.toString("UTF-8")
                }
            } finally { c.disconnect() }
        }
    }
}

/**
 * Holte Station exposes a small remote-control server for its phone remote (port 8765, fallback 8770).
 * GET /state is read-only and unauthenticated; /cmd needs the 4-digit pairing code shown by Holte Station.
 */
object HolteClient {
    private val ports = listOf(8765, 8770)

    fun state(): HolteState? {
        for (p in ports) {
            val txt = try { HorizonEngine.fetch("http://127.0.0.1:$p/state", 400_000, 400, 900) } catch (e: Exception) { continue }
            return parse(JSONObject(txt))
        }
        return null
    }

    fun parse(o: JSONObject): HolteState {
        val list = ArrayList<HolteChannel>()
        for (key in listOf("list", "mine")) {
            val a = o.optJSONArray(key) ?: continue
            for (i in 0 until a.length()) {
                val e = a.optJSONObject(i) ?: continue
                val no = e.optString("no").ifBlank { e.optString("n") }
                val name = e.optString("n").ifBlank { e.optString("name") }
                if (name.isNotBlank() && list.none { it.no == no && it.name == name }) list += HolteChannel(no, name)
            }
        }
        return HolteState(o.optBoolean("on", o.optInt("on", 0) == 1), o.optString("no").ifBlank { null }, o.optString("name").ifBlank { null }, o.optString("now").ifBlank { null }, list.take(60))
    }

    /** Switches Holte Station to a channel number. Returns false if not paired or not reachable. */
    fun tune(key: String?, no: String): Boolean {
        key ?: return false
        for (p in ports) {
            try {
                val r = HorizonEngine.fetch("http://127.0.0.1:$p/cmd?k=$key&c=num&n=${java.net.URLEncoder.encode(no, "UTF-8")}", 10_000, 400, 900)
                return r.contains("\"ok\":1")
            } catch (e: Exception) { /* try next port */ }
        }
        return false
    }
}
