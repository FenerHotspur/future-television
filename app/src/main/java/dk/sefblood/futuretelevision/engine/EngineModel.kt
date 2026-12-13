package dk.sefblood.futuretelevision.engine

/** Honest availability of one source. Nothing is ever shown as working unless it was reached. */
enum class Avail { READY, NOT_INSTALLED, NOT_CONFIGURED, UNREACHABLE, ERROR }

data class SourceStatus(val id: String, val name: String, val avail: Avail, val detail: String)

data class AppInfo(val pkg: String, val label: String, val isGame: Boolean)

data class Channel(val id: String, val name: String, val group: String, val url: String, val tvgId: String = "")

data class Programme(val channel: String, val start: Long, val stop: Long, val title: String)

data class HolteChannel(val no: String, val name: String)

/** Snapshot of Holte Station's own remote-control endpoint (GET /state). */
data class HolteState(val on: Boolean, val no: String?, val name: String?, val now: String?, val channels: List<HolteChannel>)

/** An item read from a media server (Plex / Jellyfin). */
data class ServerItem(val source: String, val id: String, val title: String, val subtitle: String, val rk: String? = null)

data class Xtream(val host: String, val user: String, val pass: String) {
    private fun enc(s: String) = java.net.URLEncoder.encode(s, "UTF-8")
    val m3uUrl get() = "${host.trimEnd('/')}/get.php?username=${enc(user)}&password=${enc(pass)}&type=m3u_plus&output=ts"
    val xmltvUrl get() = "${host.trimEnd('/')}/xmltv.php?username=${enc(user)}&password=${enc(pass)}"
}

data class ServerCfg(val url: String, val token: String, val user: String = "")

data class HorizonConfig(
    val m3u: List<String> = emptyList(),
    val xmltv: List<String> = emptyList(),
    val xtream: List<Xtream> = emptyList(),
    val plex: ServerCfg? = null,
    val jellyfin: ServerCfg? = null,
    val holteKey: String? = null,
)

data class EngineData(
    val statuses: List<SourceStatus> = emptyList(),
    val apps: List<AppInfo> = emptyList(),
    val holteInstalled: Boolean = false,
    val holte: HolteState? = null,
    val channels: List<Channel> = emptyList(),
    val epg: List<Programme> = emptyList(),
    val serverResume: List<ServerItem> = emptyList(),
    val serverRecent: List<ServerItem> = emptyList(),
    val config: HorizonConfig = HorizonConfig(),
    val configPath: String = "",
    val plex: PlexLib? = null,
    val loaded: Boolean = false,
) {
    fun installed(pkg: String) = apps.any { it.pkg == pkg }
    fun firstInstalled(pkgs: List<String>) = pkgs.firstOrNull { installed(it) }
    fun nowOn(channel: Channel, t: Long): Programme? =
        epg.firstOrNull { (it.channel == channel.tvgId || it.channel == channel.name) && t in it.start until it.stop }
}

/** Known apps, by their real Android package names. */
object Catalog {
    data class App(val name: String, val pkgs: List<String>, val hue: Float)
    const val HOLTE = "dk.sefblood.danishanttube"
    val PLEX = listOf("com.plexapp.android")
    val JELLYFIN = listOf("org.jellyfin.androidtv", "org.jellyfin.mobile")
    val YOUTUBE = listOf("com.google.android.youtube.tv", "com.liskovsoft.smarttubetv.beta", "org.smarttube.stable", "com.google.android.youtube")
    val streaming = listOf(
        App("Netflix", listOf("com.netflix.ninja", "com.netflix.mediaclient"), 0f),
        App("Disney+", listOf("com.disney.disneyplus"), 225f),
        App("Prime Video", listOf("com.amazon.amazonvideo.livingroom", "com.amazon.avod.thirdpartyclient"), 200f),
        App("Plex", PLEX, 40f),
        App("Jellyfin", JELLYFIN, 270f),
        App("YouTube", YOUTUBE, 355f),
    )
    val cloud = listOf(
        App("GeForce NOW", listOf("com.nvidia.geforcenow"), 100f),
        App("Xbox Cloud", listOf("com.gamepass", "com.microsoft.xboxone.smartglass"), 120f),
        App("Steam Link", listOf("com.valvesoftware.steamlink"), 210f),
        App("Moonlight", listOf("com.limelight"), 190f),
    )
    val emulators = listOf(
        App("RetroArch", listOf("com.retroarch", "com.retroarch.aarch64", "com.retroarch.ra32"), 30f),
        App("Lemuroid", listOf("com.swordfish.lemuroid"), 160f),
    )
}
