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
class HorizonController(context: Context, private val launcher: (Intent) -> Boolean = { false }, private val reload: () -> Unit = {}) {
    private val main = android.os.Handler(android.os.Looper.getMainLooper())
    var plexSection by mutableStateOf(0); private set
    var vhsAisle by mutableStateOf(0); private set
    var plexLink by mutableStateOf<String?>(null); private set
    private var linking = false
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

    private fun inputs() = SpaceInputs(favorites, history, lite, idleEnabled, ambient, probe, engine, plexSection, vhsAisle, plexLink)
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
        SpaceId.PLEX -> engine.plex?.let { "${it.server} · ${it.items.values.sumOf { l -> l.size }} titles" } ?: "Link your server"
        SpaceId.VHS -> engine.plex?.let { "${it.movies.size} tapes on the shelves" } ?: "Rental store"
    }

    internal fun previewState(s: NavState) { state = s }
    internal fun previewData(fav: List<Item>, hist: List<Item>) { favorites = fav; history = hist }

    /** Returns false when the key should fall through to the system (BACK on NOW = exit). */
    fun handle(input: Input): Boolean {
        if (input != Input.Idle) lastInputAt = SystemClock.uptimeMillis()
        val step = HorizonNav.reduce(state, input, ::spec)
        state = step.state
        // Sub-lists follow the selected section/aisle while the user moves through the first lane.
        if (state.focus.lane == 0 && state.overlay == dk.sefblood.futuretelevision.domain.Overlay.NONE) when (state.space) {
            SpaceId.PLEX -> plexSection = state.focus.index
            SpaceId.VHS -> vhsAisle = state.focus.index
            else -> Unit
        }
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
                val i = Intent(app, PlayerActivity::class.java).putExtra(PlayerActivity.URL, a.url).putExtra(PlayerActivity.TITLE, item.title)
                if (launcher(i)) remember(item) else say("This stream could not be opened")
            }
            is Act.PlexPlay -> playPlex(item, a.ratingKey)
            Act.PlexLink -> startPlexLink()
            Act.VhsInHolte -> {
                val no = engine.holte?.channels?.firstOrNull { it.name.contains("VHS", true) }?.no
                if (no != null) run(item.copy(act = Act.Holte(no))) else { run(item.copy(act = Act.Holte())); if (engine.holte == null) say("Open Holte Station once so HORIZON can find its VHS Video Store channel") }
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
            "play" -> if (item.act != null) { state = state.copy(overlay = dk.sefblood.futuretelevision.domain.Overlay.NONE); run(item) } else { history = (listOf(item) + history.filter { it.id != item.id }).take(12); save("hist2", history); say("Prototype title · no stream connected") }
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

    private fun plexCreds(): Triple<String, String, String>? {
        val acct = dk.sefblood.futuretelevision.engine.PlexAccount.load(app)
        val lib = engine.plex ?: return null
        return Triple(lib.base, lib.token, acct.clientId)
    }

    /** Resolves the real media part on the server, then plays it in HORIZON's player with resume. */
    private fun playPlex(item: Item, rk: String) {
        val (base, token, cid) = plexCreds() ?: run { say("Plex is not linked"); return }
        say("Opening ${item.title}…")
        thread(name = "plex-resolve") {
            val t = try { dk.sefblood.futuretelevision.engine.Plex.resolve(base, token, cid, rk) } catch (e: Exception) { null }
            main.post {
                if (t?.part == null) { say("Plex could not find a playable file for ${item.title}"); return@post }
                val sid = java.util.UUID.randomUUID().toString()
                val i = Intent(app, PlayerActivity::class.java)
                    .putExtra(PlayerActivity.URL, dk.sefblood.futuretelevision.engine.Plex.directUrl(base, token, t.part))
                    .putExtra(PlayerActivity.FALLBACK, dk.sefblood.futuretelevision.engine.Plex.transcodeUrl(base, token, cid, t.rk, t.offset, sid))
                    .putExtra(PlayerActivity.TITLE, t.title).putExtra(PlayerActivity.OFFSET, t.offset)
                    .putExtra(PlayerActivity.PLEX_BASE, base).putExtra(PlayerActivity.PLEX_TOKEN, token).putExtra(PlayerActivity.PLEX_CID, cid).putExtra(PlayerActivity.PLEX_RK, t.rk)
                if (launcher(i)) remember(item) else say("Player could not start")
            }
        }
    }

    /** Plex's own device linking: show a code, the user enters it at plex.tv/link, HORIZON finds the server. */
    private fun startPlexLink() {
        if (linking) { say("Enter ${plexLink ?: "the code"} at plex.tv/link"); return }
        linking = true
        val acct = dk.sefblood.futuretelevision.engine.PlexAccount.load(app)
        thread(name = "plex-link") {
            try {
                val (id, code) = dk.sefblood.futuretelevision.engine.Plex.createPin(acct.clientId)
                main.post { plexLink = code; say("Go to plex.tv/link and enter $code") }
                val until = System.currentTimeMillis() + 10 * 60_000
                var user: String? = null
                while (user == null && System.currentTimeMillis() < until) {
                    Thread.sleep(2500)
                    user = try { dk.sefblood.futuretelevision.engine.Plex.checkPin(acct.clientId, id) } catch (e: Exception) { null }
                }
                if (user == null) { main.post { plexLink = null; say("Plex code expired — press OK for a new one") }; return@thread }
                main.post { say("Linked · looking for your server…") }
                val srv = dk.sefblood.futuretelevision.engine.Plex.findServer(acct.clientId, user)
                if (srv == null) { main.post { plexLink = null; say("No Plex server answered from this TV") }; return@thread }
                dk.sefblood.futuretelevision.engine.PlexAccount.save(app, acct.copy(userToken = user, serverName = srv.first, base = srv.second, serverToken = srv.third))
                main.post { plexLink = null; say("Connected to ${srv.first}"); reload() }
            } catch (e: Exception) {
                android.util.Log.w("FT_PLEX", "link failed", e)
                main.post { plexLink = null; say("Plex linking failed: ${e.message ?: e.javaClass.simpleName}") }
            } finally { linking = false }
        }
    }

    fun isFavorite(item: Item) = favorites.any { it.id == item.id }

    private fun toggleLite() {
        lite = !lite
        prefs.edit().putBoolean("lite", lite).apply()
        say(if (lite) "Motion: Lite" else "Motion: Full")
    }
}
