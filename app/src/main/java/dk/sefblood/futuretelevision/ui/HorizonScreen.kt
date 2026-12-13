package dk.sefblood.futuretelevision.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import dk.sefblood.futuretelevision.HorizonController
import dk.sefblood.futuretelevision.design.Ft
import dk.sefblood.futuretelevision.domain.HorizonNav
import dk.sefblood.futuretelevision.domain.Input
import dk.sefblood.futuretelevision.domain.Overlay
import dk.sefblood.futuretelevision.domain.SpaceId
import dk.sefblood.futuretelevision.ui.components.Backdrop
import dk.sefblood.futuretelevision.ui.components.EdgeGlimpses
import dk.sefblood.futuretelevision.ui.components.MiniMap
import dk.sefblood.futuretelevision.ui.components.WhisperLine
import dk.sefblood.futuretelevision.ui.spaces.AmbientSpace
import dk.sefblood.futuretelevision.ui.spaces.DiscoverSpace
import dk.sefblood.futuretelevision.ui.spaces.GamesSpace
import dk.sefblood.futuretelevision.ui.spaces.LibrarySpace
import dk.sefblood.futuretelevision.ui.spaces.LiveSpace
import dk.sefblood.futuretelevision.ui.spaces.MySpace
import dk.sefblood.futuretelevision.ui.spaces.NowSpace
import dk.sefblood.futuretelevision.ui.spaces.SettingsSpace
import dk.sefblood.futuretelevision.ui.spaces.SpaceProps
import dk.sefblood.futuretelevision.ui.spaces.WatchSpace
import dk.sefblood.futuretelevision.ui.spaces.rememberMinuteClock
import kotlinx.coroutines.delay

/**
 * HORIZON: nine spaces on one continuous 3×3 plane. A camera glides between them;
 * only the active space (plus the one we are leaving, mid-glide) is composed.
 */
@Composable
fun HorizonScreen(c: HorizonController) {
    val s = c.state
    BoxWithConstraints(Modifier.fillMaxSize().background(Ft.Void)) {
        val wPx = constraints.maxWidth.toFloat()
        val hPx = constraints.maxHeight.toFloat()
        val cam = remember { Animatable(Offset(-wPx, -hPx), Offset.VectorConverter) }
        val rendered = remember { mutableStateListOf(s.space) }

        LaunchedEffect(s.space, wPx, hPx) {
            if (s.space !in rendered) rendered.add(s.space)
            val target = Offset(-s.space.col * wPx, -s.space.row * hPx)
            cam.animateTo(target, tween(if (c.lite) Ft.TRAVEL_LITE_MS else Ft.TRAVEL_MS, easing = Ft.Glide))
            rendered.retainAll { it == s.space }
        }

        // Idle timer: only on NOW, only when nothing is open.
        LaunchedEffect(c.lastInputAt, c.idleEnabled, s.space, s.overlay, s.idle) {
            if (c.idleEnabled && !s.idle && s.space == SpaceId.NOW && s.overlay == Overlay.NONE) {
                delay(c.idleMs)
                c.handle(Input.Idle)
            }
        }

        val tint = animateColorAsState(Ft.hue(s.space.hue, 0.6f, 0.95f), tween(900), label = "tint")
        Backdrop({ cam.value }, Size(wPx, hPx), tint, c.lite)

        for (id in rendered) key(id) {
            val spec = c.spec(id)
            val focus = if (id == s.space) HorizonNav.clamp(s.focus, spec) else null
            val props = SpaceProps(spec, focus, c.lite, c)
            Box(
                Modifier.fillMaxSize().graphicsLayer {
                    translationX = id.col * wPx + cam.value.x
                    translationY = id.row * hPx + cam.value.y
                },
            ) {
                when (id) {
                    SpaceId.NOW -> NowSpace(props)
                    SpaceId.WATCH -> WatchSpace(props)
                    SpaceId.LIVE -> LiveSpace(props)
                    SpaceId.DISCOVER -> DiscoverSpace(props)
                    SpaceId.LIBRARY -> LibrarySpace(props)
                    SpaceId.GAMES -> GamesSpace(props)
                    SpaceId.AMBIENT -> AmbientSpace(props)
                    SpaceId.MYSPACE -> MySpace(props)
                    SpaceId.SETTINGS -> SettingsSpace(props)
                }
            }
        }

        val spec = c.spec(s.space)
        val item = HorizonNav.itemAt(spec, s.focus)
        if (s.overlay == Overlay.NONE && !s.idle) {
            EdgeGlimpses(s.space) { d -> HorizonNav.edgeAhead(s, spec, d) }
        }
        MiniMap(s.space)
        val fav = (if (item.id == "now_continue") "t1" else item.id) in c.favorites
        DetailLayer(s.overlay == Overlay.DETAIL, item, fav, s.action)
        MenuArc(s.overlay == Overlay.MENU, item, c.lite, fav, s.action)
        IdleLayer(s.idle, c.ambient, c.lite, rememberMinuteClock())
        WhisperLine(c.whisper)
    }
}
