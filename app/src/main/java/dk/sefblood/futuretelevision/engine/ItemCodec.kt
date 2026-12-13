package dk.sefblood.futuretelevision.engine

import dk.sefblood.futuretelevision.domain.Act
import dk.sefblood.futuretelevision.domain.Item
import dk.sefblood.futuretelevision.domain.ItemKind

/** Favorites and history keep a snapshot of the item, so they survive a source going offline. */
object ItemCodec {
    private const val S = '\u001F'

    fun encode(i: Item): String {
        val (t, a) = when (val x = i.act) {
            is Act.LaunchApp -> "app" to x.pkg
            is Act.PlayUrl -> "url" to x.url
            is Act.YouTube -> "yt" to x.query
            is Act.Holte -> "holte" to (x.channelNo ?: "")
            is Act.PlexPlay -> "plex" to x.ratingKey
            Act.PlexLink -> "plexlink" to ""
            Act.VhsInHolte -> "vhs" to ""
            null -> "" to ""
        }
        return listOf(i.id, i.title, i.subtitle, i.meta, i.hue.toString(), i.kind.name, i.prototype.toString(), t, a)
            .joinToString(S.toString()) { it.replace(S, ' ').replace('\n', ' ') }
    }

    fun decode(s: String): Item? = try {
        val p = s.split(S)
        val act = when (p.getOrNull(7)) {
            "app" -> Act.LaunchApp(p[8]); "url" -> Act.PlayUrl(p[8]); "yt" -> Act.YouTube(p[8])
            "holte" -> Act.Holte(p[8].ifBlank { null }); "plex" -> Act.PlexPlay(p[8])
            "plexlink" -> Act.PlexLink; "vhs" -> Act.VhsInHolte; else -> null
        }
        Item(p[0], p[1], p[2], p[3], p[4].toFloat(), ItemKind.valueOf(p[5]), p[6].toBoolean(), act = act)
    } catch (e: Exception) { null }
}
