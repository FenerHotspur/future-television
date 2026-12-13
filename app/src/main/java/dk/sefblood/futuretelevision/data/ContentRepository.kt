package dk.sefblood.futuretelevision.data

import dk.sefblood.futuretelevision.domain.Act
import dk.sefblood.futuretelevision.domain.Axis
import dk.sefblood.futuretelevision.domain.Item
import dk.sefblood.futuretelevision.domain.ItemKind
import dk.sefblood.futuretelevision.domain.Lane
import dk.sefblood.futuretelevision.domain.SpaceId
import dk.sefblood.futuretelevision.domain.SpaceSpec
import dk.sefblood.futuretelevision.engine.Avail
import dk.sefblood.futuretelevision.engine.Catalog
import dk.sefblood.futuretelevision.engine.EngineData
import dk.sefblood.futuretelevision.engine.ServerItem

/** Inputs that shape the spaces. */
data class SpaceInputs(
    val favorites: List<Item>,
    val history: List<Item>,
    val lite: Boolean,
    val idleEnabled: Boolean,
    val ambient: String,
    val probe: LiveProbe?,
    val engine: EngineData = EngineData(),
    val plexSection: Int = 0,
    val vhsAisle: Int = 0,
    val plexLink: String? = null,
)

data class AmbientScene(val id: String, val name: String, val hue: Float, val mood: String)

/**
 * Builds every space from the HORIZON engine. Real sources first; prototype titles appear only
 * when nothing real is connected, and are always labelled as prototypes.
 */
object ContentRepository {

    val titles = listOf(
        Item("t1", "Saltwater Hours", "A lighthouse keeper's last winter", "Drama · 1h 52m", 24f),
        Item("t2", "The Quiet Line", "Night trains across the north", "Documentary · 58m", 205f),
        Item("t3", "North of Light", "Seven people, one polar night", "Series · 6 episodes", 262f),
        Item("t4", "Copenhagen, 05:40", "A city before it wakes", "Short film · 18m", 40f),
        Item("t5", "Paper Moons", "An animator rebuilds her studio", "Documentary · 1h 14m", 330f),
        Item("t6", "Glass Orchard", "Botanists racing a cold spring", "Drama · 1h 40m", 150f),
        Item("t7", "Low Tide Atlas", "Maps drawn by the sea", "Series · 4 episodes", 188f),
        Item("t8", "Static Bloom", "Pirate radio, 1987", "Drama · 2h 03m", 352f),
    )

    val scenes = listOf(
        AmbientScene("dusk", "Nordic Dusk", 28f, "Warm horizon, slow light"),
        AmbientScene("rain", "Rain Window", 212f, "Cool city rain"),
        AmbientScene("paper", "Paper Light", 40f, "Soft daylight on paper"),
        AmbientScene("water", "Still Water", 180f, "Ripples on a dark lake"),
    )

    fun title(id: String) = titles.firstOrNull { it.id == id }

    private fun yt(id: String, t: String, q: String, hue: Float, e: EngineData) = Item(
        id, t, "YouTube · $q", if (e.firstInstalled(Catalog.YOUTUBE) != null) "Opens YouTube" else "YouTube app not installed",
        hue, ItemKind.SHORTCUT, prototype = false, act = Act.YouTube(q),
    )

    private fun server(s: ServerItem, e: EngineData, hue: Float): Item {
        val pkg = e.firstInstalled(if (s.source == "Plex") Catalog.PLEX else Catalog.JELLYFIN)
        if (s.rk != null) return Item(s.id, s.title, s.subtitle, "Plex · plays in HORIZON", hue, ItemKind.TITLE, prototype = false, act = Act.PlexPlay(s.rk))
        return Item(s.id, s.title, s.subtitle, "${s.source}${if (pkg == null) " · app not installed" else ""}", hue, ItemKind.TITLE, prototype = false, act = pkg?.let { Act.LaunchApp(it) })
    }

    private fun app(a: Catalog.App, e: EngineData, kind: ItemKind = ItemKind.APP): Item {
        val pkg = e.firstInstalled(a.pkgs)
        return Item("app:${a.name}", a.name, if (pkg != null) "Installed" else "Not installed", if (pkg != null) "Opens ${a.name}" else "Not installed on this TV", a.hue, kind, prototype = false, act = pkg?.let { Act.LaunchApp(it) })
    }

    fun holteItem(e: EngineData): Item {
        val h = e.holte
        val sub = when {
            !e.holteInstalled -> "Not installed"
            h == null -> "Opens at its last channel"
            h.on -> "On air · ${listOfNotNull(h.no, h.name).joinToString(" ")}"
            else -> "Ready"
        }
        return Item("holte", "Holte Station", sub, if (e.holteInstalled) "Opens Holte Station" else "Install Holte Station to use it here", 32f, ItemKind.SHORTCUT, prototype = false, act = if (e.holteInstalled) Act.Holte() else null)
    }

    fun continueItem(c: SpaceInputs): Item =
        c.history.firstOrNull() ?: c.engine.serverResume.firstOrNull()?.let { server(it, c.engine, 24f) } ?: titles[0]

    fun spec(id: SpaceId, c: SpaceInputs): SpaceSpec {
        val e = c.engine
        return when (id) {
            SpaceId.NOW -> {
                val live = (c.favorites.firstOrNull { it.kind == ItemKind.CHANNEL } ?: e.channels.firstOrNull()?.let { channelItem(it, e) })
                    ?.copy(id = "now_live")
                    ?: Item("now_live", "Live", c.probe?.let { "${it.inputs.size} inputs · " + (it.channelCount?.let { n -> "$n channels" } ?: "no playlist yet") } ?: "Scanning…", "Opens LIVE", 352f, ItemKind.SHORTCUT, prototype = false, target = SpaceId.LIVE)
                SpaceSpec(id, Axis.ROWS, listOf(Lane("threads", listOf(
                    continueItem(c),
                    live,
                    holteItem(e).copy(id = "now_holte"),
                    Item("now_ambient", "Ambient", (scenes.firstOrNull { it.id == c.ambient } ?: scenes.first()).name, "Opens AMBIENT", 262f, ItemKind.SHORTCUT, prototype = false, target = SpaceId.AMBIENT),
                ))))
            }
            SpaceId.WATCH -> {
                val cont = (e.serverResume.map { server(it, e, 24f) } + c.history.filter { it.kind == ItemKind.TITLE })
                    .distinctBy { it.id }.ifEmpty { titles.take(4) }
                SpaceSpec(id, Axis.COLUMNS, listOf(Lane("reel", cont.take(8) + Catalog.streaming.map { app(it, e) })))
            }
            SpaceId.DISCOVER -> {
                val signals = e.serverRecent.take(5).map { server(it, e, 200f) }.ifEmpty {
                    listOf(
                        yt("d1", "Documentaries", "full documentary", 200f, e),
                        yt("d2", "Movie trailers", "official trailer 2026", 352f, e),
                        yt("d3", "Nordic nature", "nordic nature 4k", 150f, e),
                        yt("d4", "Space & science", "space documentary 4k", 250f, e),
                        yt("d5", "Copenhagen walks", "copenhagen walk 4k", 40f, e),
                    )
                }
                SpaceSpec(id, Axis.ROWS, listOf(
                    Lane("signals", signals),
                    Lane("filters", listOf(
                        yt("f1", "Short films", "award winning short film", 28f, e),
                        yt("f2", "Live concerts", "live concert full", 300f, e),
                        yt("f3", "Danish TV history", "dansk tv arkiv", 212f, e),
                        yt("f4", "Slow TV", "slow tv train ride", 180f, e),
                    )),
                ))
            }
            SpaceId.LIVE -> {
                val p = c.probe
                val inputs = p?.inputs?.mapIndexed { i, n -> Item("in$i", n, "TV input", "Reported by Android", 352f - i * 18f, ItemKind.LIVE_SOURCE, prototype = false) } ?: emptyList()
                val favIds = c.favorites.map { it.id }.toSet()
                val chans = e.channels.sortedByDescending { it.id in favIds.map { f -> f } }.map { channelItem(it, e) }
                val info = if (chans.isEmpty()) listOf(Item("addsrc", "Add a playlist", "M3U · M3U8 · Xtream · XMLTV", "Edit horizon.txt on this TV", 200f, ItemKind.INFO, prototype = false)) else emptyList()
                SpaceSpec(id, Axis.COLUMNS, listOf(Lane("sources", (chans.take(400) + inputs + info).ifEmpty { listOf(Item("scan", "Scanning…", kind = ItemKind.INFO, actionable = false, prototype = false)) })))
            }
            SpaceId.LIBRARY -> {
                fun orEmpty(l: List<Item>, what: String, hint: String) = l.ifEmpty { listOf(Item("empty_$what", "Nothing here yet", hint, kind = ItemKind.INFO, actionable = false, prototype = false)) }
                val sources = listOf(
                    holteItem(e),
                    Item("lib_plex", "Plex", e.plex?.server ?: "Not linked yet", "Opens PLEX", 38f, ItemKind.SHORTCUT, prototype = false, target = SpaceId.PLEX),
                    Item("lib_vhs", "VHS Store", "${e.plex?.movies?.size ?: 0} tapes", "Opens the VHS STORE", 355f, ItemKind.SHORTCUT, prototype = false, target = SpaceId.VHS),
                ) + (e.serverResume + e.serverRecent).distinctBy { it.id }.take(6).map { server(it, e, 40f) }
                SpaceSpec(id, Axis.COLUMNS, listOf(
                    Lane("Continue", orEmpty(c.history.take(8), "hist", "What you play appears here")),
                    Lane("Favorites", orEmpty(c.favorites.take(8), "fav", "MENU → Favorite on anything")),
                    Lane("Sources", sources),
                ))
            }
            SpaceId.GAMES -> {
                val games = e.apps.filter { it.isGame }.map { Item("game:${it.pkg}", it.label, "Installed game", "Opens ${it.label}", (it.pkg.hashCode() % 360).toFloat(), ItemKind.APP, prototype = false, act = Act.LaunchApp(it.pkg)) }
                val gamePkgs = games.map { it.id.removePrefix("game:") }.toSet()
                val extra = (Catalog.emulators + Catalog.cloud).filter { a -> e.firstInstalled(a.pkgs)?.let { it !in gamePkgs } == true }.map { app(it, e) }
                val missingCloud = Catalog.cloud.filter { a -> e.firstInstalled(a.pkgs) == null }.take(2).map {
                    Item("cloud:${it.name}", it.name, "Cloud gaming", "Not installed · needs its own app and account", it.hue, ItemKind.INFO, prototype = false)
                }
                val all = (games + extra).ifEmpty { listOf(Item("nogames", "No games", "No games installed", "Games installed on this TV appear here", 172f, ItemKind.INFO, prototype = false)) }
                SpaceSpec(id, Axis.ROWS, listOf(Lane("spines", all + missingCloud)))
            }
            SpaceId.AMBIENT -> SpaceSpec(id, Axis.ROWS, listOf(
                Lane("scenes", scenes.map { Item(it.id, it.name, it.mood, if (it.id == c.ambient) "Active" else "Select to use", it.hue, ItemKind.AMBIENT_SCENE, prototype = false) }),
                Lane("videos", listOf(
                    yt("a1", "Fireplace", "fireplace 4k 10 hours", 28f, e),
                    yt("a2", "Ocean deep", "deep ocean 4k relaxing", 200f, e),
                    yt("a3", "Planets", "planets 4k ambient", 250f, e),
                    yt("a4", "Rain", "rain on window 4k", 212f, e),
                    yt("a5", "Ambient music", "ambient music for focus", 280f, e),
                )),
            ))
            SpaceId.HOLTE -> {
                val h = e.holte
                val open = holteItem(e).copy(title = if (e.holteInstalled) "Open Holte Station" else "Holte Station")
                val chans = h?.channels?.map {
                    Item("hs:${it.no}:${it.name}", it.name, "Channel ${it.no}", if (e.config.holteKey != null) "Tunes Holte Station to ${it.no}" else "Opens Holte Station", 32f, ItemKind.CHANNEL, prototype = false, act = Act.Holte(it.no))
                } ?: emptyList()
                SpaceSpec(id, Axis.COLUMNS, listOf(Lane("holte", listOf(open) + chans)))
            }
            SpaceId.PLEX -> {
                val px = e.plex
                if (px == null) SpaceSpec(id, Axis.COLUMNS, listOf(Lane("link", listOf(linkItem(c)))))
                else {
                    val secs = buildList {
                        add("Continue" to px.onDeck); add("Recently added" to px.recent)
                        px.sections.forEach { s -> add(s.title to px.items[s.key].orEmpty()) }
                        if (px.collections.isNotEmpty()) add("Collections" to px.collections)
                    }
                    val sel = c.plexSection.coerceIn(0, secs.lastIndex)
                    val lane0 = secs.mapIndexed { i, (t, l) -> Item("px_sec_$i", t, "${l.size} titles", px.server, 38f, ItemKind.INFO, prototype = false) }
                    val lane1 = secs[sel].second.map { plexItem(it) }.ifEmpty { listOf(Item("px_empty", "Nothing here", "This section is empty", kind = ItemKind.INFO, actionable = false, prototype = false)) }
                    SpaceSpec(id, Axis.COLUMNS, listOf(Lane("sections", lane0), Lane(secs[sel].first, lane1)))
                }
            }
            SpaceId.VHS -> {
                val px = e.plex
                val holteVhs = Item("vhs_holte", "Holte Station's VHS Video Store", if (e.holteInstalled) "Opens the store inside Holte Station" else "Holte Station not installed", if (e.config.holteKey != null) "Paired · opens the store directly" else "Needs the Holte Station remote code to open the store directly", 355f, ItemKind.SHORTCUT, prototype = false, act = if (e.holteInstalled) Act.VhsInHolte else null)
                if (px == null) SpaceSpec(id, Axis.ROWS, listOf(Lane("aisles", listOf(linkItem(c), holteVhs))))
                else {
                    val movies = px.movies
                    val genres = listOf("All tapes") + movies.flatMap { it.genres }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.take(7).map { it.key }
                    val sel = c.vhsAisle.coerceIn(0, genres.lastIndex)
                    val aisle = if (sel == 0) movies else movies.filter { genres[sel] in it.genres }
                    val lane0 = genres.mapIndexed { i, g -> Item("vhs_g_$i", g, "${if (i == 0) movies.size else movies.count { g in it.genres }} tapes", "Aisle", 355f, ItemKind.INFO, prototype = false) } + holteVhs
                    val tapes = aisle.map { plexItem(it) }.ifEmpty { listOf(Item("vhs_empty", "Empty shelf", "No films in this aisle", kind = ItemKind.INFO, actionable = false, prototype = false)) }
                    SpaceSpec(id, Axis.ROWS, listOf(Lane("aisles", lane0), Lane("tapes", tapes)))
                }
            }
            SpaceId.SETTINGS -> SpaceSpec(
                id, Axis.COLUMNS, listOf(
                    Lane("settings", listOf(
                        Item("set_motion", "Motion quality", if (c.lite) "Lite" else "Full", "Lite removes parallax, wall rotation and light drift", 212f, ItemKind.SETTING, prototype = false),
                        Item("set_idle", "Ambient when idle", if (c.idleEnabled) "After 90 s" else "Off", "Shows AMBIENT on NOW after inactivity", 262f, ItemKind.SETTING, prototype = false),
                        Item("set_src", "Sources file", e.configPath.ifBlank { "…" }, "Add playlists, Plex, Jellyfin and the Holte Station code here (one per line)", 200f, ItemKind.SETTING, prototype = false),
                    ) + e.statuses.map {
                        Item("st_${it.id}", it.name, it.detail, statusWord(it.avail), when (it.avail) { Avail.READY -> 150f; Avail.ERROR -> 0f; else -> 212f }, ItemKind.INFO, prototype = false)
                    } + listOf(
                        Item("set_live", "TV inputs", c.probe?.summary ?: "Scanning…", "Measured on this device", 352f, ItemKind.SETTING, prototype = false),
                        Item("set_about", "About", "Future Television 0.3 · HORIZON", "Local profile · nothing leaves this TV", 40f, ItemKind.SETTING, prototype = false),
                    )),
                ),
            )
        }
    }

    fun plexItem(m: dk.sefblood.futuretelevision.engine.PlexMeta): Item = Item(
        "plex:${m.rk}", m.title, m.sub,
        listOfNotNull(m.genres.take(2).joinToString(" · ").ifBlank { null }, if (m.offset > 0 && m.duration > 0) "${(m.offset * 100 / m.duration)}% watched" else null).joinToString(" · "),
        (m.rk.hashCode().mod(360)).toFloat(), ItemKind.TITLE, prototype = false, act = Act.PlexPlay(m.rk),
    )

    fun linkItem(c: SpaceInputs) = Item(
        "px_link", if (c.plexLink != null) "Code ${c.plexLink}" else "Link your Plex server",
        if (c.plexLink != null) "Go to plex.tv/link and enter the code" else "Press OK to get a code — no typing on the TV",
        "Uses Plex's own sign-in (plex.tv/link). The token stays on this TV.", 38f, ItemKind.SHORTCUT, prototype = false, act = Act.PlexLink,
    )

    fun statusWord(a: Avail) = when (a) {
        Avail.READY -> "Connected"; Avail.NOT_INSTALLED -> "Not installed"; Avail.NOT_CONFIGURED -> "Not configured"
        Avail.UNREACHABLE -> "Unreachable"; Avail.ERROR -> "Failed — HORIZON keeps running"
    }

    fun channelItem(ch: dk.sefblood.futuretelevision.engine.Channel, e: EngineData): Item {
        val now = e.nowOn(ch, System.currentTimeMillis())
        return Item(ch.id, ch.name, now?.title ?: ch.group, ch.group, 352f, ItemKind.CHANNEL, prototype = false, act = Act.PlayUrl(ch.url))
    }
}
