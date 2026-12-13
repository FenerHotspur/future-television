package dk.sefblood.futuretelevision.engine

import java.text.SimpleDateFormat
import java.util.Locale

/** horizon.txt — one source per line. Lines starting with # are comments. */
object ConfigParser {
    const val TEMPLATE = """# HORIZON sources — one per line. Nothing here is required.
# m3u <url>                         user-provided M3U/M3U8 playlist
# xmltv <url>                       XMLTV programme guide
# xtream <http://host:port> <user> <password>
# plex <http://ip:32400> <X-Plex-Token>
# jellyfin <http://ip:8096> <api-key> <user-id>
# holtekey <4-digit code>           Holte Station remote code (lets HORIZON switch its channels)
"""

    fun parse(text: String): HorizonConfig {
        var c = HorizonConfig()
        text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }.forEach { line ->
            val p = line.split(Regex("\\s+"))
            when (p[0].lowercase()) {
                "m3u", "m3u8" -> if (p.size >= 2) c = c.copy(m3u = c.m3u + p[1])
                "xmltv", "epg" -> if (p.size >= 2) c = c.copy(xmltv = c.xmltv + p[1])
                "xtream" -> if (p.size >= 4) c = c.copy(xtream = c.xtream + Xtream(p[1], p[2], p[3]))
                "plex" -> if (p.size >= 3) c = c.copy(plex = ServerCfg(p[1].trimEnd('/'), p[2]))
                "jellyfin" -> if (p.size >= 4) c = c.copy(jellyfin = ServerCfg(p[1].trimEnd('/'), p[2], p[3]))
                "holtekey" -> if (p.size >= 2 && p[1].matches(Regex("\\d{4}"))) c = c.copy(holteKey = p[1])
            }
        }
        return c
    }
}

object M3u {
    private val attr = Regex("([a-zA-Z0-9-]+)=\"([^\"]*)\"")

    fun parse(text: String, limit: Int = 2000): List<Channel> {
        val out = ArrayList<Channel>()
        var pending: Pair<Map<String, String>, String>? = null
        for (raw in text.lineSequence()) {
            val line = raw.trim()
            if (line.startsWith("#EXTINF", ignoreCase = true)) {
                val attrs = attr.findAll(line).associate { it.groupValues[1].lowercase() to it.groupValues[2] }
                val name = line.substringAfterLast(',', "").trim()
                pending = attrs to name
            } else if (line.isNotEmpty() && !line.startsWith("#") && pending != null) {
                val (a, n) = pending
                val name = n.ifBlank { a["tvg-name"] ?: line }
                out += Channel("ch:" + line.hashCode().toString(16), name, a["group-title"]?.ifBlank { null } ?: "Channels", line, a["tvg-id"] ?: "")
                pending = null
                if (out.size >= limit) break
            }
        }
        return out
    }
}

object Xmltv {
    private val prog = Regex("<programme\\b([^>]*)>(.*?)</programme>", RegexOption.DOT_MATCHES_ALL)
    private val attr = Regex("([a-z]+)=\"([^\"]*)\"")
    private val title = Regex("<title[^>]*>(.*?)</title>", RegexOption.DOT_MATCHES_ALL)

    fun time(s: String): Long? = try {
        val f = SimpleDateFormat(if (s.length > 14) "yyyyMMddHHmmss Z" else "yyyyMMddHHmmss", Locale.US)
        f.parse(s.trim())?.time
    } catch (e: Exception) { null }

    /** Keeps only programmes inside [from, to) to stay small on a TV. */
    fun parse(text: String, from: Long, to: Long, limit: Int = 4000): List<Programme> {
        val out = ArrayList<Programme>()
        for (m in prog.findAll(text)) {
            val a = attr.findAll(m.groupValues[1]).associate { it.groupValues[1] to it.groupValues[2] }
            val start = time(a["start"] ?: continue) ?: continue
            val stop = time(a["stop"] ?: continue) ?: continue
            if (stop <= from || start >= to) continue
            val t = title.find(m.groupValues[2])?.groupValues?.get(1)?.let(::unescape) ?: continue
            out += Programme(a["channel"] ?: "", start, stop, t)
            if (out.size >= limit) break
        }
        return out
    }

    fun unescape(s: String) = s.replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&apos;", "'").trim()
}

/** Plex returns XML MediaContainers; read Video/Directory titles only. */
object PlexXml {
    private val el = Regex("<(Video|Directory)\\b([^>]*)>")
    private val attr = Regex("([a-zA-Z]+)=\"([^\"]*)\"")

    fun items(xml: String, limit: Int = 12): List<ServerItem> = el.findAll(xml).mapNotNull { m ->
        val a = attr.findAll(m.groupValues[2]).associate { it.groupValues[1] to Xmltv.unescape(it.groupValues[2]) }
        val t = a["title"] ?: return@mapNotNull null
        val show = a["grandparentTitle"] ?: a["parentTitle"]
        ServerItem("Plex", "plex:" + (a["ratingKey"] ?: t), show ?: t, if (show != null) t else (a["year"] ?: a["type"] ?: ""))
    }.take(limit).toList()
}
