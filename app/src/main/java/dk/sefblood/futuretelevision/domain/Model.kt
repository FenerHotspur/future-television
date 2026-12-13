package dk.sefblood.futuretelevision.domain

/** Remote direction on the 3x3 HORIZON map. */
enum class Dir(val dc: Int, val dr: Int) { UP(0, -1), DOWN(0, 1), LEFT(-1, 0), RIGHT(1, 0) }

/** The nine spaces of HORIZON, positioned like a compass around NOW. */
enum class SpaceId(val title: String, val tagline: String, val col: Int, val row: Int, val hue: Float) {
    GAMES("GAMES", "Play — here, or beyond", 0, 0, 150f),
    DISCOVER("DISCOVER", "Something new is waiting", 1, 0, 205f),
    AMBIENT("AMBIENT", "Let the room breathe", 2, 0, 262f),
    WATCH("WATCH", "Pick up where you left off", 0, 1, 28f),
    NOW("NOW", "", 1, 1, 222f),
    LIVE("LIVE", "Happening right now", 2, 1, 352f),
    HOLTE("HOLTE STATION", "Your own television station", 0, 2, 32f),
    LIBRARY("LIBRARY", "Everything you kept", 1, 2, 40f),
    SETTINGS("SETTINGS", "System & preferences", 2, 2, 212f),
    // Beyond the 3×3 room: reached by walking left from WATCH and from HOLTE STATION.
    PLEX("PLEX", "Your own film and series server", -1, 1, 38f),
    VHS("VHS STORE", "The video rental store", -1, 2, 355f);

    fun neighbor(d: Dir): SpaceId? = entries.firstOrNull { it.col == col + d.dc && it.row == row + d.dr }
}

enum class ItemKind { TITLE, LIVE_SOURCE, AMBIENT_SCENE, SETTING, GAME, PROFILE, INFO, SHORTCUT, APP, CHANNEL }

/** What happens when an item is activated. Every action targets a real, verifiable Android mechanism. */
sealed interface Act {
    data class LaunchApp(val pkg: String) : Act
    data class PlayUrl(val url: String) : Act
    data class YouTube(val query: String) : Act
    data class Holte(val channelNo: String? = null) : Act
    data class PlexPlay(val ratingKey: String) : Act
    data object PlexLink : Act
    data object VhsInHolte : Act
}

data class Item(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val meta: String = "",
    val hue: Float = 220f,
    val kind: ItemKind = ItemKind.TITLE,
    /** True when the item is demo content / not connected to a real service yet. */
    val prototype: Boolean = true,
    val actionable: Boolean = true,
    val target: SpaceId? = null,
    val act: Act? = null,
)

/** ROWS: items flow left→right, lanes stack top→bottom. COLUMNS: items flow top→bottom, lanes sit side by side. */
enum class Axis { ROWS, COLUMNS }

data class Lane(val label: String, val items: List<Item>)

data class SpaceSpec(val id: SpaceId, val axis: Axis, val lanes: List<Lane>) {
    init {
        require(lanes.isNotEmpty() && lanes.all { it.items.isNotEmpty() }) { "Space $id needs at least one item per lane" }
    }
}
