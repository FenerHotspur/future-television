package dk.sefblood.futuretelevision.data

import dk.sefblood.futuretelevision.domain.Axis
import dk.sefblood.futuretelevision.domain.Item
import dk.sefblood.futuretelevision.domain.ItemKind
import dk.sefblood.futuretelevision.domain.Lane
import dk.sefblood.futuretelevision.domain.SpaceId
import dk.sefblood.futuretelevision.domain.SpaceSpec

/** Inputs that shape the spaces. */
data class SpaceInputs(
    val favorites: Set<String>,
    val history: List<String>,
    val lite: Boolean,
    val idleEnabled: Boolean,
    val ambient: String,
    val probe: LiveProbe?,
)

data class AmbientScene(val id: String, val name: String, val hue: Float, val mood: String)

/**
 * Phase-1 content. Titles are invented PROTOTYPE entries (no streams, no rights claimed);
 * live sources come from the device probe; settings are real.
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

    fun spec(id: SpaceId, c: SpaceInputs): SpaceSpec = when (id) {
        SpaceId.NOW -> SpaceSpec(
            id, Axis.ROWS, listOf(
                Lane("threads", listOf(
                    titles[0].copy(id = "now_continue", title = "Continue · ${titles[0].title}", subtitle = "38 min left", meta = "Prototype content"),
                    Item("now_live", "Live", c.probe?.summary ?: "Scanning TV inputs…", "Opens LIVE", 352f, ItemKind.SHORTCUT, prototype = false, target = SpaceId.LIVE),
                    Item("now_ambient", "Ambient", (scenes.firstOrNull { it.id == c.ambient } ?: scenes.first()).name, "Opens AMBIENT", 262f, ItemKind.SHORTCUT, prototype = false, target = SpaceId.AMBIENT),
                )),
            ),
        )
        SpaceId.WATCH -> SpaceSpec(id, Axis.COLUMNS, listOf(Lane("reel", titles.take(6))))
        SpaceId.DISCOVER -> SpaceSpec(
            id, Axis.ROWS, listOf(
                Lane("signals", titles.takeLast(5)),
                Lane("moods", listOf(
                    Item("m1", "Slow cinema", hue = 28f, kind = ItemKind.INFO, meta = "Mood filter — Phase 4"),
                    Item("m2", "Nordic noir", hue = 212f, kind = ItemKind.INFO, meta = "Mood filter — Phase 4"),
                    Item("m3", "Real stories", hue = 150f, kind = ItemKind.INFO, meta = "Mood filter — Phase 4"),
                    Item("m4", "Short & bright", hue = 40f, kind = ItemKind.INFO, meta = "Mood filter — Phase 4"),
                )),
            ),
        )
        SpaceId.LIVE -> {
            val p = c.probe
            val sources = when {
                p == null -> listOf(Item("scan", "Scanning…", kind = ItemKind.LIVE_SOURCE, actionable = false, prototype = false))
                p.inputs.isEmpty() -> listOf(Item("noinput", "No TV inputs reported", "This TV exposes no inputs to apps", kind = ItemKind.LIVE_SOURCE, prototype = false))
                else -> p.inputs.mapIndexed { i, n -> Item("in$i", n, "TV input · reported by Android", kind = ItemKind.LIVE_SOURCE, hue = 352f - i * 18f, prototype = false) }
            }
            SpaceSpec(
                id, Axis.COLUMNS, listOf(
                    Lane("sources", sources + Item("m3u", "Add M3U / IPTV list", "Alternative source", "Prototype — Phase 4", 200f, ItemKind.LIVE_SOURCE)),
                ),
            )
        }
        SpaceId.LIBRARY -> {
            val fav = c.favorites.mapNotNull { title(it) }
            val hist = c.history.mapNotNull { title(it) }
            fun orEmpty(l: List<Item>, what: String) = l.ifEmpty { listOf(Item("empty_$what", "Nothing here yet", "Use Favorite in any title", kind = ItemKind.INFO, actionable = false)) }
            SpaceSpec(
                id, Axis.COLUMNS, listOf(
                    Lane("History", orEmpty(hist, "hist")),
                    Lane("Favorites", orEmpty(fav, "fav")),
                    Lane("Saved", orEmpty(emptyList(), "saved")),
                ),
            )
        }
        SpaceId.GAMES -> SpaceSpec(
            id, Axis.ROWS, listOf(
                Lane("spines", listOf(
                    Item("g1", "Installed games", "Games on this TV", "Reads launchable games — Phase 4", 150f, ItemKind.GAME),
                    Item("g2", "Retro", "Emulators if installed", "Detects RetroArch etc. — Phase 4", 40f, ItemKind.GAME),
                    Item("g3", "Cloud", "Streamed games", "PROTOTYPE — needs a cloud gaming service", 205f, ItemKind.GAME),
                    Item("g4", "Console", "PlayStation / Xbox via HDMI", "Switches TV input — via LIVE", 262f, ItemKind.GAME),
                    Item("g5", "Controllers", "Pair and test", "System Bluetooth — Phase 4", 330f, ItemKind.GAME),
                )),
            ),
        )
        SpaceId.AMBIENT -> SpaceSpec(
            id, Axis.ROWS, listOf(
                Lane("scenes", scenes.map { Item(it.id, it.name, it.mood, if (it.id == c.ambient) "Active" else "Select to use", it.hue, ItemKind.AMBIENT_SCENE, prototype = false) }),
            ),
        )
        SpaceId.MYSPACE -> SpaceSpec(
            id, Axis.ROWS, listOf(
                Lane("me", listOf(
                    Item("p1", "Profile", "One local profile", "Multi-profile — Phase 4", 300f, ItemKind.PROFILE),
                    Item("p2", "Language", "English", "More languages — Phase 4", 212f, ItemKind.PROFILE),
                    Item("p3", "Viewing rhythm", "Evenings", "Learns locally, never uploads", 28f, ItemKind.PROFILE),
                    Item("p4", "Kids space", "Off", "Prototype — Phase 4", 150f, ItemKind.PROFILE),
                )),
            ),
        )
        SpaceId.SETTINGS -> SpaceSpec(
            id, Axis.COLUMNS, listOf(
                Lane("settings", listOf(
                    Item("set_motion", "Motion quality", if (c.lite) "Lite" else "Full", "Lite removes parallax and light drift", 212f, ItemKind.SETTING, prototype = false),
                    Item("set_idle", "Ambient when idle", if (c.idleEnabled) "After 90 s" else "Off", "Shows AMBIENT on NOW after inactivity", 262f, ItemKind.SETTING, prototype = false),
                    Item("set_live", "Live TV access", c.probe?.summary ?: "Scanning…", "Measured on this device", 352f, ItemKind.SETTING, prototype = false),
                    Item("set_about", "About", "Future Television 0.1 · HORIZON", "Phase 1 prototype", 40f, ItemKind.SETTING, prototype = false),
                )),
            ),
        )
    }
}
