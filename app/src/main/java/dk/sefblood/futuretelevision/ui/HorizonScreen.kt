package dk.sefblood.futuretelevision.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import dk.sefblood.futuretelevision.HorizonController
import dk.sefblood.futuretelevision.design.Ft
import dk.sefblood.futuretelevision.domain.Dir
import dk.sefblood.futuretelevision.domain.HorizonNav
import dk.sefblood.futuretelevision.domain.Input
import dk.sefblood.futuretelevision.domain.Overlay
import dk.sefblood.futuretelevision.domain.SpaceId
import dk.sefblood.futuretelevision.ui.components.Compass
import dk.sefblood.futuretelevision.ui.components.GlobalBackdrop
import dk.sefblood.futuretelevision.ui.components.PortalLabel
import dk.sefblood.futuretelevision.ui.components.StatusLine
import dk.sefblood.futuretelevision.ui.components.WhisperLine
import dk.sefblood.futuretelevision.ui.spaces.AmbientSpace
import dk.sefblood.futuretelevision.ui.spaces.Atmosphere
import dk.sefblood.futuretelevision.ui.spaces.DiscoverSpace
import dk.sefblood.futuretelevision.ui.spaces.GamesSpace
import dk.sefblood.futuretelevision.ui.spaces.LibrarySpace
import dk.sefblood.futuretelevision.ui.spaces.LiveSpace
import dk.sefblood.futuretelevision.ui.spaces.HolteSpace
import dk.sefblood.futuretelevision.ui.spaces.PlexSpace
import dk.sefblood.futuretelevision.ui.spaces.VhsSpace
import dk.sefblood.futuretelevision.ui.spaces.NowSpace
import dk.sefblood.futuretelevision.ui.spaces.SettingsSpace
import dk.sefblood.futuretelevision.ui.spaces.SpaceProps
import dk.sefblood.futuretelevision.ui.spaces.WatchSpace
import dk.sefblood.futuretelevision.ui.spaces.rememberMinuteClock
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * HORIZON 0.2 — the room.
 * The nine spaces are walls of one continuous room around the viewer. The active space faces you;
 * its four neighbours stand at an angle at the edges of vision (portals), so you can see where you
 * can go. Moving turns the camera: walls swing in and out with real perspective (rotationX/Y).
 * Only the active space (and the one being left, mid-turn) is fully composed; portals are cheap.
 *
 * [previewCamera] / [previewFull] freeze the camera for rendered previews of transitions.
 */
@Composable
fun HorizonScreen(c: HorizonController, previewCamera: Offset? = null, previewFull: List<SpaceId>? = null) {
    val s = c.state
    BoxWithConstraints(Modifier.fillMaxSize().background(Ft.Void)) {
        val cam = remember { Animatable(Offset(s.space.col.toFloat(), s.space.row.toFloat()), Offset.VectorConverter) }
        val full = remember { mutableStateListOf(s.space) }

        LaunchedEffect(s.space) {
            if (s.space !in full) full.add(s.space)
            cam.animateTo(Offset(s.space.col.toFloat(), s.space.row.toFloat()), tween(if (c.lite) Ft.TRAVEL_LITE_MS else Ft.TRAVEL_MS, easing = Ft.Glide))
            full.retainAll { it == s.space }
        }
        LaunchedEffect(c.lastInputAt, c.idleEnabled, s.space, s.overlay, s.idle) {
            if (c.idleEnabled && !s.idle && s.space == SpaceId.NOW && s.overlay == Overlay.NONE) {
                delay(c.idleMs); c.handle(Input.Idle)
            }
        }

        val camera: () -> Offset = { previewCamera ?: cam.value }
        val fullSet = previewFull ?: full.toList()
        val portals = fullSet.flatMap { f -> Dir.entries.mapNotNull { f.neighbor(it) } }.distinct().filter { it !in fullSet }
        val spec = c.spec(s.space)
        val ahead = if (s.overlay == Overlay.NONE) Dir.entries.filter { HorizonNav.edgeAhead(s, spec, it) }.mapNotNull { s.space.neighbor(it) }.toSet() else emptySet()
        val lensGlow by animateFloatAsState(if (s.space == SpaceId.NOW && s.focus.index == 0) 1f else 0.35f, tween(400), label = "lens")
        val animate = !c.lite

        GlobalBackdrop(camera, c.lite)

        for (id in fullSet) key("f", id) {
            val spaceSpec = c.spec(id)
            val focus = if (id == s.space) HorizonNav.clamp(s.focus, spaceSpec) else null
            val props = SpaceProps(spaceSpec, focus, c.lite, c)
            SpaceLayer(id, camera, c.lite) {
                val scene = if (id == SpaceId.AMBIENT && focus != null) props.current.id else c.ambient
                Atmosphere(id, scene, if (id == SpaceId.NOW) lensGlow else 0.35f, animate = animate && focus != null)
                when (id) {
                    SpaceId.NOW -> NowSpace(props)
                    SpaceId.WATCH -> WatchSpace(props)
                    SpaceId.LIVE -> LiveSpace(props)
                    SpaceId.DISCOVER -> DiscoverSpace(props)
                    SpaceId.LIBRARY -> LibrarySpace(props)
                    SpaceId.GAMES -> GamesSpace(props)
                    SpaceId.AMBIENT -> AmbientSpace(props)
                    SpaceId.HOLTE -> HolteSpace(props)
                    SpaceId.SETTINGS -> SettingsSpace(props)
                    SpaceId.PLEX -> PlexSpace(props)
                    SpaceId.VHS -> VhsSpace(props)
                }
            }
        }

        // Portals stand at the edges of vision, in front of the active wall's margins (the stage never uses them).
        for (id in portals) key("p", id) {
            val hl by animateFloatAsState(if (id in ahead) 1f else 0f, tween(Ft.FOCUS_MS), label = "portal")
            // Portals appear once the camera has settled, so a turn shows walls, not clutter.
            val settle = { val k = camera(); (1f - (abs(k.x - s.space.col) + abs(k.y - s.space.row)) * 3f).coerceIn(0f, 1f) }
            SpaceLayer(id, camera, c.lite, settle) {
                Atmosphere(id, c.ambient, 0.35f, animate = false)
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.42f - 0.22f * hl)))
                val dCol = id.col - s.space.col; val dRow = id.row - s.space.row
                when {
                    dCol > 0 -> PortalLabel(id, c.portalHint(id), Alignment.CenterStart, true, hl)
                    dCol < 0 -> PortalLabel(id, c.portalHint(id), Alignment.CenterEnd, true, hl)
                    dRow < 0 -> PortalLabel(id, c.portalHint(id), Alignment.BottomCenter, false, hl)
                    else -> PortalLabel(id, c.portalHint(id), Alignment.TopCenter, false, hl)
                }
            }
        }
        val item = HorizonNav.itemAt(spec, s.focus)
        val now = rememberMinuteClock()
        if (!s.idle) {
            StatusLine(now)
            Compass(s.space, { camera().x }, { camera().y })
        }
        val fav = c.isFavorite(item)
        val poster = c.engine.plex?.let { px -> px.find(item.id.removePrefix("plex:"))?.let { m -> px.poster(m.thumb) } }?.takeIf { item.id.startsWith("plex:") }
        DetailLayer(s.overlay == Overlay.DETAIL, item, fav, s.action, poster)
        MenuArc(s.overlay == Overlay.MENU, item, c.lite, fav, s.action)
        IdleLayer(s.idle, c.ambient, c.lite, now)
        WhisperLine(c.whisper)
    }
}

/**
 * Places one space in the room relative to the camera. dx/dy are in "walls": 0 = facing you,
 * ±1 = neighbour standing at the edge of vision.
 */
@Composable
private fun SpaceLayer(id: SpaceId, camera: () -> Offset, lite: Boolean, fade: () -> Float = { 1f }, content: @Composable () -> Unit) {
    val corner = RoundedCornerShape(22.dp)
    Box(
        Modifier.fillMaxSize().graphicsLayer {
            val c = camera()
            val dx = id.col - c.x
            val dy = id.row - c.y
            val ax = abs(dx); val ay = abs(dy)
            val m = min(1.2f, max(ax, ay))
            // Lite has no rotation, so walls must stand further out to show the same thin edge.
            translationX = dx * size.width * (if (lite) 0.8f else 0.6f)
            translationY = dy * size.height * (if (lite) 0.84f else 0.66f)
            if (!lite) {
                rotationY = -dx * 50f
                rotationX = dy * 36f
            }
            val sc = 1f - 0.14f * min(1f, m)
            scaleX = sc; scaleY = sc
            alpha = (1f - 0.5f * min(ax, ay) - 0.15f * max(0f, m - 1f)).coerceIn(0f, 1f) * fade()
            cameraDistance = 9f * density
            shape = if (m > 0.02f) corner else RectangleShape
            clip = m > 0.02f
        },
    ) { content() }
}
