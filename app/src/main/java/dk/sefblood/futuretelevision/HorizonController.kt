package dk.sefblood.futuretelevision

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dk.sefblood.futuretelevision.data.ContentRepository
import dk.sefblood.futuretelevision.data.LiveProbe
import dk.sefblood.futuretelevision.data.SpaceInputs
import dk.sefblood.futuretelevision.domain.Act
import dk.sefblood.futuretelevision.domain.Effect
import dk.sefblood.futuretelevision.domain.HorizonNav
import dk.sefblood.futuretelevision.domain.Input
import dk.sefblood.futuretelevision.domain.Item
import dk.sefblood.futuretelevision.domain.ItemKind
import dk.sefblood.futuretelevision.domain.NavState
import dk.sefblood.futuretelevision.domain.SpaceId
import dk.sefblood.futuretelevision.domain.SpaceSpec
import dk.sefblood.futuretelevision.engine.Catalog
import dk.sefblood.futuretelevision.engine.EngineData
import dk.sefblood.futuretelevision.engine.HolteClient
import dk.sefblood.futuretelevision.engine.ItemCodec
import kotlin.concurrent.thread

data class Whisper(val text: String, val stamp: Long)

/** Single owner of UI state. [launcher] starts other apps (returns false if it could not). */
class HorizonController(context: Context, private val launcher: (Intent) -> Boolean = { false }) {
    private val app = context.applicationContext ?: context
    private val prefs = app.getSharedPreferences("ft", Context.MODE_PRIVATE)
    private val SEP = "\u001E"

    var state by mutableStateOf(NavState()); private set
    var lite by mutableStateOf(prefs.getBoolean("lite", false)); private set
    var idleEnabled by mutableStateOf(prefs.getBoolean("idle", true)); private set
    var ambient by mutableStateOf(prefs.getString("ambient", "dusk") ?: "dusk"); private set
    var favorites by mutableStateOf(load("fav2")); private set
    var history by mutableStateOf(load("hist2")); private set
    var probe by mutableStateOf<LiveProbe?>(null)
    var engine by mutableStateOf(EngineData())
    var whisper by mutableStateOf<Whisper?>(null); private set
    var lastInputAt by mutableLongStateOf(SystemClock.uptimeMillis()); private set
    var idleMs = 90_000L

    private fun load(key: String): List<Item> =
        (prefs.getString(key, "") ?: "").split(SEP).filter { it.isNotBlank() }.mapNotNull { ItemCodec.decode(it) }

    private fun save(key: String, l: List<Item>) = prefs.edit().putString(key, l.joinToString(SEP) { ItemCodec.encode(it) }).apply()

    private fun inputs() = SpaceInputs(favorites, history, lite, idleEnabled, ambient, probe, engine)
    fun spec(id: SpaceId): SpaceSpec = ContentRepository.spec(id, inputs())
    fun continueItem(): Item = ContentRepository.continueItem(inputs())

    /** One line a neighbour shows through its portal. */
    fun portalHint(id: SpaceId): String = when (id) {
        SpaceId.NOW -> continueItem().title
        SpaceId.WATCH -> "${Catalog.streaming.count { engine.firstInstalled(it.pkgs) != null }} services installed"
        SpaceId.LIVE -> if (engine.channels.isNotEmpty()) "${engine.channels.size} channels" else probe?.summary ?: "Scanning TV inputs…"
        SpaceId.DISCOVER -> "Documentaries · trailers · nature"
        SpaceId.LIBRARY -> "${favorites.size} favorites · ${history.size} recent"
        SpaceId.GAMES -> "${engine.apps.count { it.isGame }} games installed"
        SpaceId.AMBIENT -> (ContentRepository.scenes.firstOrNull { it.id == ambient } ?: ContentRepository.scenes.first()).name
        SpaceId.HOLTE -> ContentRepository.holteItem(engine).subtitle
        SpaceId.SETTINGS -> if (lite) "Motion · Lite" else "Motion · Full"
    }

    internal fun previewState(s: NavState) { state = s }
    internal fun previewData(fav: List<Item>, hist: List<Item>) { favorites = fav; history = hist }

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

    private fun remember(item: Item) {
        if (item.act == null) return
        history = (listOf(item) + history.filter { it.id != item.id }).take(12)
        save("hist2", history)
    }

    /** Runs an item's action. Everything here is a real Android mechanism or an honest message. */
    private fun run(item: Item) {
        when (val a = item.act) {
            is Act.LaunchApp -> {
                val pm = app.packageManager
                val i = pm.getLeanbackLaunchIntentForPackage(a.pkg) ?: pm.getLaunchIntentForPackage(a.pkg)
                if (i != null && launcher(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) remember(item) else say("${item.title} is not available on this TV")
            }
            is Act.PlayUrl -> {
                val i = Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(a.url), "video/*").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (launcher(i)) remember(item) else say("No video player installed for this stream")
            }
            is Act.YouTube -> {
                val pkg = engine.firstInstalled(Catalog.YOUTUBE)
                val i = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=" + Uri.encode(a.query))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (pkg != null) i.setPackage(pkg)
                if (pkg != null && launcher(i)) remember(item) else say("YouTube is not installed on this TV")
            }
            is Act.Holte -> {
                if (!engine.holteInstalled) { say("Holte Station is not installed on this TV"); return }
                val key = engine.config.holteKey
                val no = a.channelNo
                if (no != null && key != null) thread(name = "holte-tune") { HolteClient.tune(key, no) }
                val pm = app.packageManager
                val i = pm.getLeanbackLaunchIntentForPackage(Catalog.HOLTE) ?: pm.getLaunchIntentForPackage(Catalog.HOLTE)
                if (i != null && launcher(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) {
                    remember(item)
                    if (no != null && key == null) say("Add the Holte Station remote code to horizon.txt to jump to channels")
                } else say("Holte Station could not be opened")
            }
            null -> say(listOf(item.subtitle, item.meta).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { item.title })
        }
    }

    private fun activate(e: Effect.Activate) {
        val item = e.item
        when (e.action) {
            "favorite" -> {
                if (item.act == null) { say("Only playable things can be favorites"); return }
                val on = favorites.none { it.id == item.id }
                favorites = if (on) listOf(item) + favorites else favorites.filter { it.id != item.id }
                save("fav2", favorites)
                say(if (on) "Saved to LIBRARY · Favorites" else "Removed from Favorites")
            }
            "play" -> if (item.act != null) run(item) else { history = (listOf(item) + history.filter { it.id != item.id }).take(12); save("hist2", history); say("Prototype title · no stream connected") }
            "info" -> say(listOf(item.subtitle, item.meta).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { item.title })
            "motion" -> toggleLite()
            "select" -> when (item.kind) {
                ItemKind.AMBIENT_SCENE -> { ambient = item.id; prefs.edit().putString("ambient", ambient).apply(); say("${item.title} is now your ambient scene") }
                ItemKind.SETTING -> when (item.id) {
                    "set_motion" -> toggleLite()
                    "set_idle" -> { idleEnabled = !idleEnabled; prefs.edit().putBoolean("idle", idleEnabled).apply(); say(if (idleEnabled) "Ambient when idle: on" else "Ambient when idle: off") }
                    else -> say(item.meta)
                }
                else -> run(item)
            }
        }
    }

    fun isFavorite(item: Item) = favorites.any { it.id == item.id }

    private fun toggleLite() {
        lite = !lite
        prefs.edit().putBoolean("lite", lite).apply()
        say(if (lite) "Motion: Lite" else "Motion: Full")
    }
}
