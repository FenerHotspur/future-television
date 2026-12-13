package dk.sefblood.futuretelevision

import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.lifecycleScope
import dk.sefblood.futuretelevision.data.LiveTvProbe
import dk.sefblood.futuretelevision.domain.Dir
import dk.sefblood.futuretelevision.domain.Input
import dk.sefblood.futuretelevision.engine.HorizonEngine
import dk.sefblood.futuretelevision.ui.HorizonScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private lateinit var controller: HorizonController
    private val engine by lazy { HorizonEngine(this) }
    private val consumedDowns = HashSet<Int>()

    override fun onCreate(savedInstanceState: Bundle?) {
        val t0 = SystemClock.uptimeMillis()
        super.onCreate(savedInstanceState)
        controller = HorizonController(this, { i ->
            try { startActivity(i); true } catch (e: Exception) { Log.w("FT_LAUNCH", "launch failed", e); false }
        }, { lastRefresh = 0L; refresh() })
        intent?.getLongExtra("ft_idle_ms", 0L)?.takeIf { it > 0 }?.let { controller.idleMs = it }
        setContent { HorizonScreen(controller) }
        window.decorView.post { Log.i("FT_PERF", "first frame posted ${SystemClock.uptimeMillis() - t0} ms") }
        lifecycleScope.launch {
            controller.probe = withContext(Dispatchers.IO) { LiveTvProbe.run(applicationContext) }
        }
    }

    private var lastRefresh = 0L

    /** Sources are re-read when HORIZON returns to the front (e.g. back from Holte Station), at most every 20 s. */
    override fun onResume() {
        super.onResume()
        val now = SystemClock.uptimeMillis()
        if (now - lastRefresh < 20_000 && controller.engine.loaded) return
        lastRefresh = now
        refresh()
    }

    private fun refresh() {
        lifecycleScope.launch {
            val data = try { engine.load() } catch (t: Throwable) { Log.w("FT_ENGINE", "load failed", t); null }
            if (data != null) controller.engine = data
        }
    }

    private fun map(e: KeyEvent): Input? = when (e.keyCode) {
        KeyEvent.KEYCODE_DPAD_UP -> Input.Move(Dir.UP, e.repeatCount > 0)
        KeyEvent.KEYCODE_DPAD_DOWN -> Input.Move(Dir.DOWN, e.repeatCount > 0)
        KeyEvent.KEYCODE_DPAD_LEFT -> Input.Move(Dir.LEFT, e.repeatCount > 0)
        KeyEvent.KEYCODE_DPAD_RIGHT -> Input.Move(Dir.RIGHT, e.repeatCount > 0)
        KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER, KeyEvent.KEYCODE_BUTTON_A -> Input.Ok
        KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_ESCAPE, KeyEvent.KEYCODE_BUTTON_B -> Input.Back
        KeyEvent.KEYCODE_MENU, KeyEvent.KEYCODE_BUTTON_Y -> Input.Menu
        KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_MEDIA_PLAY, KeyEvent.KEYCODE_MEDIA_PAUSE -> Input.PlayPause
        else -> null
    }

    /**
     * All remote input goes through one deterministic state machine, independent of
     * Compose focus — so focus can never be lost or trapped. HOME is never intercepted.
     */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val input = map(event) ?: return super.dispatchKeyEvent(event)
        return when (event.action) {
            KeyEvent.ACTION_DOWN -> {
                // OK/BACK/MENU act once per press; arrows may repeat inside a space.
                if (event.repeatCount > 0 && input !is Input.Move) return true
                val consumed = controller.handle(input)
                if (consumed) consumedDowns.add(event.keyCode) else consumedDowns.remove(event.keyCode)
                consumed || super.dispatchKeyEvent(event)
            }
            KeyEvent.ACTION_UP -> if (consumedDowns.remove(event.keyCode)) true else super.dispatchKeyEvent(event)
            else -> super.dispatchKeyEvent(event)
        }
    }
}
