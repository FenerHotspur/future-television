package dk.sefblood.futuretelevision

import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dk.sefblood.futuretelevision.data.ContentRepository
import dk.sefblood.futuretelevision.data.LiveProbe
import dk.sefblood.futuretelevision.data.SpaceInputs
import dk.sefblood.futuretelevision.domain.Effect
import dk.sefblood.futuretelevision.domain.HorizonNav
import dk.sefblood.futuretelevision.domain.Input
import dk.sefblood.futuretelevision.domain.ItemKind
import dk.sefblood.futuretelevision.domain.NavState
import dk.sefblood.futuretelevision.domain.SpaceId
import dk.sefblood.futuretelevision.domain.SpaceSpec

data class Whisper(val text: String, val stamp: Long)

/** Single owner of UI state. Survives nothing on purpose except prefs: simple and leak-free. */
class HorizonController(context: Context) {
    private val prefs = (context.applicationContext ?: context).getSharedPreferences("ft", Context.MODE_PRIVATE)

    var state by mutableStateOf(NavState()); private set
    var lite by mutableStateOf(prefs.getBoolean("lite", false)); private set
    var idleEnabled by mutableStateOf(prefs.getBoolean("idle", true)); private set
    var ambient by mutableStateOf(prefs.getString("ambient", "dusk") ?: "dusk"); private set
    var favorites by mutableStateOf(prefs.getStringSet("fav", emptySet())?.toSet() ?: emptySet()); private set
    var history by mutableStateOf(prefs.getString("hist", "")!!.split(',').filter { it.isNotBlank() }); private set
    var probe by mutableStateOf<LiveProbe?>(null)
    var whisper by mutableStateOf<Whisper?>(null); private set
    var lastInputAt by mutableLongStateOf(SystemClock.uptimeMillis()); private set
    var idleMs = 90_000L

    /** One line a neighbour shows through its portal. */
    fun portalHint(id: SpaceId): String = when (id) {
        SpaceId.NOW -> "${ContentRepository.titles[0].title} · 38 min left"
        SpaceId.WATCH -> "${ContentRepository.titles[0].title} · 6 in the reel"
        SpaceId.LIVE -> probe?.summary ?: "Scanning TV inputs…"
        SpaceId.DISCOVER -> "5 new signals"
        SpaceId.LIBRARY -> "${favorites.size} favorites · ${history.size} in history"
        SpaceId.GAMES -> "5 ways to play"
        SpaceId.AMBIENT -> (ContentRepository.scenes.firstOrNull { it.id == ambient } ?: ContentRepository.scenes.first()).name
        SpaceId.MYSPACE -> "Local profile"
        SpaceId.SETTINGS -> if (lite) "Motion · Lite" else "Motion · Full"
    }

    /** For rendered previews only. */
    internal fun previewState(s: NavState) { state = s }
    internal fun previewData(fav: Set<String>, hist: List<String>) { favorites = fav; history = hist }

    private fun inputs() = SpaceInputs(favorites, history, lite, idleEnabled, ambient, probe)
    fun spec(id: SpaceId): SpaceSpec = ContentRepository.spec(id, inputs())

    /** Returns false when the key should fall through to the system (BACK on NOW = exit). */
    fun handle(input: Input): Boolean {
        if (input != Input.Idle) lastInputAt = SystemClock.uptimeMillis()
        val step = HorizonNav.reduce(state, input, ::spec)
        state = step.state
        when (val e = step.effect) {
            is Effect.Activate -> activate(e)
            Effect.Exit, Effect.None -> Unit
        }
        return step.consumed
    }

    private fun say(t: String) { whisper = Whisper(t, SystemClock.uptimeMillis()) }

    private fun baseId(id: String) = if (id == "now_continue") "t1" else id

    private fun activate(e: Effect.Activate) {
        val item = e.item
        when (e.action) {
            "favorite" -> {
                val id = baseId(item.id)
                if (ContentRepository.title(id) == null) { say("Favorites hold titles only"); return }
                favorites = if (id in favorites) favorites - id else favorites + id
                prefs.edit().putStringSet("fav", favorites).apply()
                say(if (id in favorites) "Saved to LIBRARY · Favorites" else "Removed from Favorites")
            }
            "play" -> {
                val id = baseId(item.id)
                if (ContentRepository.title(id) != null) {
                    history = (listOf(id) + history.filter { it != id }).take(8)
                    prefs.edit().putString("hist", history.joinToString(",")).apply()
                }
                say("Prototype title · no stream connected · added to History")
            }
            "info" -> say(listOf(item.subtitle, item.meta).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { item.title })
            "motion" -> toggleLite()
            "select" -> when (item.kind) {
                ItemKind.AMBIENT_SCENE -> { ambient = item.id; prefs.edit().putString("ambient", ambient).apply(); say("${item.title} is now your ambient scene") }
                ItemKind.SETTING -> when (item.id) {
                    "set_motion" -> toggleLite()
                    "set_idle" -> { idleEnabled = !idleEnabled; prefs.edit().putBoolean("idle", idleEnabled).apply(); say(if (idleEnabled) "Ambient when idle: on" else "Ambient when idle: off") }
                    "set_live" -> say(probe?.let { "${it.summary} · ${it.inputs.size} input(s)" } ?: "Scanning…")
                    else -> say("Future Television 0.1 · HORIZON · Phase 1")
                }
                ItemKind.LIVE_SOURCE -> say(if (item.prototype) "${item.title}: ${item.meta}" else "${item.title} · switching inputs arrives in Phase 4")
                else -> say(item.meta.ifBlank { item.title })
            }
        }
    }

    private fun toggleLite() {
        lite = !lite
        prefs.edit().putBoolean("lite", lite).apply()
        say(if (lite) "Motion: Lite" else "Motion: Full")
    }
}
