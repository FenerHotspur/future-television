package dk.sefblood.futuretelevision

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.widget.Toast
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import dk.sefblood.futuretelevision.engine.Http
import dk.sefblood.futuretelevision.engine.Plex
import kotlin.concurrent.thread

/**
 * HORIZON's own player (Media3/ExoPlayer). Plays Plex direct streams (falls back to Plex HLS transcoding
 * if the TV cannot decode the file), resumes at the saved position, and reports progress back to Plex.
 * Also plays live playlist streams. BACK returns to HORIZON.
 */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class PlayerActivity : Activity() {
    companion object {
        const val URL = "url"; const val FALLBACK = "fallback"; const val TITLE = "title"; const val OFFSET = "offset"
        const val PLEX_BASE = "pb"; const val PLEX_TOKEN = "pt"; const val PLEX_CID = "pc"; const val PLEX_RK = "rk"
    }

    private var player: ExoPlayer? = null
    private lateinit var view: PlayerView
    private val ui = Handler(Looper.getMainLooper())
    private var usedFallback = false

    private val report = object : Runnable {
        override fun run() { timeline(if (player?.isPlaying == true) "playing" else "paused"); ui.postDelayed(this, 10_000) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        view = PlayerView(this).apply {
            keepScreenOn = true
            setShowBuffering(PlayerView.SHOW_BUFFERING_ALWAYS)
            controllerShowTimeoutMs = 3500
        }
        setContentView(view)
        val url = intent.getStringExtra(URL) ?: run { finish(); return }
        val p = ExoPlayer.Builder(this).build()
        player = p; view.player = p
        // Subtitles only in the user's languages; a file's "default" foreign track is not forced on.
        p.trackSelectionParameters = p.trackSelectionParameters.buildUpon()
            .setPreferredTextLanguages("tr", "da", "en")
            .setIgnoredTextSelectionFlags(androidx.media3.common.C.SELECTION_FLAG_DEFAULT)
            .setPreferredAudioLanguages("da", "en", "tr")
            .build()
        p.setMediaItem(MediaItem.fromUri(url))
        val off = intent.getLongExtra(OFFSET, 0L)
        if (off > 0) p.seekTo(off)
        p.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                val fb = intent.getStringExtra(FALLBACK)
                if (!usedFallback && fb != null) {
                    usedFallback = true
                    p.setMediaItem(MediaItem.Builder().setUri(fb).setMimeType(MimeTypes.APPLICATION_M3U8).build())
                    p.prepare(); p.play()
                } else {
                    Toast.makeText(this@PlayerActivity, "Cannot play: ${error.errorCodeName}", Toast.LENGTH_LONG).show(); finish()
                }
            }
            override fun onPlaybackStateChanged(state: Int) { if (state == Player.STATE_ENDED) { timeline("stopped"); finish() } }
        })
        p.prepare(); p.playWhenReady = true
        intent.getStringExtra(TITLE)?.let { Toast.makeText(this, it, Toast.LENGTH_SHORT).show() }
        if (intent.getStringExtra(PLEX_RK) != null) ui.postDelayed(report, 10_000)
    }

    private fun timeline(state: String) {
        val rk = intent.getStringExtra(PLEX_RK) ?: return
        val p = player ?: return
        val dur = p.duration.takeIf { it > 0 } ?: return
        // Fallback (transcode) streams start at the resume offset, so add it back.
        val t = p.currentPosition + if (usedFallback) intent.getLongExtra(OFFSET, 0L) else 0L
        val url = Plex.timelineUrl(intent.getStringExtra(PLEX_BASE)!!, intent.getStringExtra(PLEX_TOKEN)!!, intent.getStringExtra(PLEX_CID)!!, rk, state, t, dur + if (usedFallback) intent.getLongExtra(OFFSET, 0L) else 0L)
        thread(name = "plex-timeline") { try { Http.request(url, mapOf("Accept" to "application/json"), maxBytes = 20_000) } catch (_: Exception) { } }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean = view.dispatchKeyEvent(event) || super.dispatchKeyEvent(event)

    override fun onStop() {
        super.onStop()
        ui.removeCallbacks(report)
        timeline("stopped")
        player?.release(); player = null
        finish() // never keep a decoder alive in the background on a TV
    }
}
