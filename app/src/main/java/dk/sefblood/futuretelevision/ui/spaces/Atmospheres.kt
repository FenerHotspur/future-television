package dk.sefblood.futuretelevision.ui.spaces

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import dk.sefblood.futuretelevision.data.ContentRepository
import dk.sefblood.futuretelevision.design.Ft
import dk.sefblood.futuretelevision.domain.SpaceId
import dk.sefblood.futuretelevision.ui.components.AmbientScene
import dk.sefblood.futuretelevision.ui.components.drawHueArt
import dk.sefblood.futuretelevision.ui.components.softEllipse
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.sin

/**
 * Each space owns an environment, drawn in one cheap Canvas pass (no blur, no bitmaps).
 * The same drawing serves the full space and its portal seen from a neighbour.
 */
@Composable
fun Atmosphere(id: SpaceId, ambientScene: String, lensGlow: Float, animate: Boolean) {
    if (id == SpaceId.AMBIENT) { AmbientScene(ambientScene, animate); return }
    val drift: State<Float>? = if (animate && id == SpaceId.NOW) {
        rememberInfiniteTransition(label = "lens").animateFloat(0f, 1f, infiniteRepeatable(tween(30000, easing = LinearEasing), RepeatMode.Reverse), label = "d")
    } else null
    Canvas(Modifier.fillMaxSize()) {
        when (id) {
            SpaceId.NOW -> drawLens(lensGlow, drift?.value ?: 0.5f)
            SpaceId.WATCH -> drawTheatre()
            SpaceId.LIVE -> drawBroadcast()
            SpaceId.DISCOVER -> drawPlanetarium()
            SpaceId.LIBRARY -> drawArchive()
            SpaceId.GAMES -> drawArena()
            SpaceId.HOLTE -> drawStation()
            SpaceId.PLEX -> drawVault()
            SpaceId.VHS -> drawVideoStore()
            SpaceId.SETTINGS -> drawCalmPlane()
            SpaceId.AMBIENT -> Unit
        }
    }
}

/** NOW: two vast arcs of the room open a lens of light; the current story lives inside it. */
fun DrawScope.drawLens(glow: Float, drift: Float) {
    val w = size.width; val h = size.height
    val hy = h * 0.43f
    val band = h * 0.16f
    drawRect(Brush.verticalGradient(listOf(Ft.Night, Ft.Deep, Ft.Void)))
    val cont = ContentRepository.titles[0]
    translate(top = hy - h * 0.64f) { drawHueArt(cont.hue + 196f, 7, drift, reflection = false) } // story seen through the lens, re-lit in the room's blue
    drawRect(Color.Black.copy(alpha = 0.18f))
    val ow = w * 1.9f; val oh = h * 1.25f
    val top = Offset(w / 2f - ow / 2f, hy - band - oh)
    val bottom = Offset(w / 2f - ow / 2f, hy + band)
    val g = 0.55f + 0.45f * glow
    for ((tl, up) in listOf(top to true, bottom to false)) {
        drawOval(Brush.verticalGradient(if (up) listOf(Ft.Void, Ft.Deep) else listOf(Ft.Deep, Ft.Void), startY = tl.y, endY = tl.y + oh), tl, Size(ow, oh))
        drawOval(Ft.Light.copy(alpha = 0.10f * g), tl, Size(ow, oh), style = Stroke(18.dp.toPx()))
        drawOval(
            Brush.horizontalGradient(listOf(Color.Transparent, Ft.Light.copy(alpha = 0.55f * g), Ft.Core.copy(alpha = 0.9f * g), Ft.Light.copy(alpha = 0.55f * g), Color.Transparent), startX = 0f, endX = w),
            tl, Size(ow, oh), style = Stroke(1.6.dp.toPx()),
        )
    }
    // The horizon streak: the signature light of HORIZON, resting on the lower lip of the lens.
    for ((dy, len, a) in listOf(Triple(band * 0.86f, 0.3f, 1f))) {
        val y = hy + dy; val half = w * len * (0.8f + 0.2f * glow)
        drawLine(
            Brush.horizontalGradient(listOf(Color.Transparent, Ft.Light.copy(alpha = 0.6f * a * g), Ft.Core.copy(alpha = a * g), Ft.Light.copy(alpha = 0.6f * a * g), Color.Transparent), startX = w / 2f - half, endX = w / 2f + half),
            Offset(w / 2f - half, y), Offset(w / 2f + half, y), 1.4.dp.toPx(),
        )
    }
    softEllipse(Offset(w / 2f, hy + band), w * 0.36f, h * 0.05f, Ft.Light.copy(alpha = 0.22f * g))
}

/** WATCH: a dark auditorium, ceiling light converging on one screen. */
fun DrawScope.drawTheatre() {
    val w = size.width; val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFF080A1C), Ft.Void, Color(0xFF05050C))))
    for (i in -4..4) {
        val x0 = w / 2f + i * w * 0.16f; val x1 = w / 2f + i * w * 0.05f
        drawLine(
            Brush.linearGradient(listOf(Ft.Light.copy(alpha = 0.32f), Color.Transparent), Offset(x0, 0f), Offset(x1, h * 0.15f)),
            Offset(x0, 0f), Offset(x1, h * 0.15f), 2.5.dp.toPx(), cap = StrokeCap.Round,
        )
    }
    softEllipse(Offset(w * 0.4f, h * 0.68f), w * 0.42f, h * 0.12f, Ft.hue(240f, 0.4f, 0.8f, 0.16f))
}

/** LIVE: a broadcast dial; the red hand is the present minute. */
fun DrawScope.drawBroadcast() {
    val w = size.width; val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFF031019), Ft.Void)))
    val c = Offset(w * 0.69f, h * 0.5f); val r = h * 0.34f
    drawCircle(Brush.radialGradient(listOf(Ft.hue(195f, 0.6f, 0.5f, 0.16f), Color.Transparent), c, r * 1.5f), r * 1.5f, c)
    for (k in 1..5) drawCircle(Ft.Ink.copy(alpha = 0.05f + 0.02f * k), r * (0.3f + 0.18f * k), c, style = Stroke(1f))
    for (m in 0 until 60) {
        val a = Math.toRadians(m * 6.0 - 90.0); val long = m % 5 == 0
        val r0 = r * (if (long) 1.12f else 1.16f); val r1 = r * 1.2f
        drawLine(Ft.Ink.copy(alpha = if (long) 0.45f else 0.15f), Offset(c.x + r0 * cos(a).toFloat(), c.y + r0 * sin(a).toFloat()), Offset(c.x + r1 * cos(a).toFloat(), c.y + r1 * sin(a).toFloat()), 1.2.dp.toPx())
    }
    val cal = Calendar.getInstance()
    val minute = cal.get(Calendar.MINUTE) + cal.get(Calendar.SECOND) / 60f
    drawArc(Ft.LiveRed.copy(alpha = 0.22f), -90f, minute * 6f, false, Offset(c.x - r * 1.04f, c.y - r * 1.04f), Size(r * 2.08f, r * 2.08f), style = Stroke(6.dp.toPx()))
    val a = Math.toRadians(minute * 6.0 - 90.0)
    val tip = Offset(c.x + r * 1.2f * cos(a).toFloat(), c.y + r * 1.2f * sin(a).toFloat())
    drawLine(Brush.linearGradient(listOf(Color.Transparent, Ft.LiveRed), c, tip), c, tip, 2.dp.toPx())
    drawCircle(Brush.radialGradient(listOf(Ft.LiveRed.copy(alpha = 0.7f), Color.Transparent), tip, 16.dp.toPx()), 16.dp.toPx(), tip)
    drawCircle(Ft.LiveRed, 4.dp.toPx(), tip)
}

/** DISCOVER: a planetarium; the planet's limb glows below the orbits of the unknown. */
fun DrawScope.drawPlanetarium() {
    val w = size.width; val h = size.height
    drawRect(Ft.Void)
    for (i in 0 until 140) {
        val x = ((i * 7919) % 1000) / 1000f * w; val y = ((i * 104729) % 1000) / 1000f * h * 0.85f
        drawCircle(Ft.Ink.copy(alpha = 0.12f + (i % 5) * 0.08f), (0.5f + (i % 3) * 0.45f).dp.toPx(), Offset(x, y))
    }
    val oc = Offset(w / 2f, h * 0.5f)
    for (k in 1..5) {
        val rx = w * (0.1f + 0.085f * k); val ry = rx * 0.3f
        drawOval(Ft.Ink.copy(alpha = 0.07f), Offset(oc.x - rx, oc.y - ry), Size(rx * 2f, ry * 2f), style = Stroke(1f))
    }
    val pc = Offset(w / 2f, h * 1.62f); val pr = h * 0.8f
    drawCircle(Brush.radialGradient(listOf(Ft.Light.copy(alpha = 0.28f), Color.Transparent), Offset(w / 2f, h * 0.82f), w * 0.45f), w * 0.45f, Offset(w / 2f, h * 0.82f))
    drawCircle(Brush.verticalGradient(listOf(Color(0xFF1A2742), Color(0xFF04070E)), startY = pc.y - pr, endY = pc.y), pr, pc)
    drawCircle(Ft.Light.copy(alpha = 0.6f), pr, pc, style = Stroke(1.4.dp.toPx()))
}

/** LIBRARY: a stratified archive corridor receding to a quiet light. */
fun DrawScope.drawArchive() {
    val w = size.width; val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFF0B0E14), Color(0xFF06080C))))
    val c = Offset(w / 2f, h * 0.48f)
    drawCircle(Brush.radialGradient(listOf(Ft.Core.copy(alpha = 0.14f), Color.Transparent), c, w * 0.3f), w * 0.3f, c)
    for (i in 0..18) {
        val t = i / 18f; val k = t * t
        val ow = w * (0.18f + 1.9f * k); val oh = h * (0.12f + 1.5f * k)
        val tl = Offset(c.x - ow / 2f, c.y - oh / 2f)
        drawOval(Ft.Ink.copy(alpha = 0.035f + 0.03f * (1f - t)), tl, Size(ow, oh), style = Stroke(1f))
        if (i % 3 == 1) drawArc(Ft.Core.copy(alpha = 0.16f * (1f - t * 0.6f)), 195f, 150f, false, tl, Size(ow, oh), style = Stroke(2.dp.toPx()))
    }
}

/** GAMES: an arena ring; the cartridges stand on it. */
fun DrawScope.drawArena() {
    val w = size.width; val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFF02100F), Ft.Void)))
    val c = Offset(w / 2f, h * 0.76f); val rw = w * 0.78f; val rh = h * 0.18f
    val tl = Offset(c.x - rw / 2f, c.y - rh / 2f)
    softEllipse(c, rw / 2f, rh / 2f, Ft.hue(172f, 0.6f, 0.7f, 0.2f))
    drawOval(Ft.hue(172f, 0.5f, 1f, 0.12f), tl, Size(rw, rh), style = Stroke(16.dp.toPx()))
    drawOval(Ft.hue(172f, 0.35f, 1f, 0.8f), tl, Size(rw, rh), style = Stroke(1.5.dp.toPx()))
}

/** MY SPACE: a single soft light from above, a disc to stand on. */
fun DrawScope.drawPortraitLight() {
    val w = size.width; val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFF0B0717), Ft.Void)))
    val p = Path().apply {
        moveTo(w * 0.47f, 0f); lineTo(w * 0.24f, h * 0.8f); lineTo(w * 0.76f, h * 0.8f); lineTo(w * 0.53f, 0f); close()
    }
    drawPath(p, Brush.verticalGradient(listOf(Ft.hue(275f, 0.3f, 1f, 0.12f), Color.Transparent), endY = h * 0.8f))
    softEllipse(Offset(w / 2f, h * 0.8f), w * 0.3f, h * 0.06f, Ft.hue(275f, 0.3f, 1f, 0.22f))
}

/** HOLTE STATION: a warm broadcast room; one phosphor screen glowing in the dark. */
fun DrawScope.drawStation() {
    val w = size.width; val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFF120B06), Ft.Void)))
    val l = w * 0.56f; val t = h * 0.2f; val sw = w * 0.32f; val sh = h * 0.44f
    softEllipse(Offset(l + sw / 2f, t + sh / 2f), sw * 0.95f, sh * 0.9f, Color(0x33FFB060))
    drawRoundRect(Color(0xFF1C140E), Offset(l - 14.dp.toPx(), t - 14.dp.toPx()), Size(sw + 28.dp.toPx(), sh + 28.dp.toPx()), androidx.compose.ui.geometry.CornerRadius(26.dp.toPx()))
    drawRoundRect(Brush.radialGradient(listOf(Color(0xFF4A3218), Color(0xFF1A120A)), Offset(l + sw / 2f, t + sh / 2f), sw * 0.7f), Offset(l, t), Size(sw, sh), androidx.compose.ui.geometry.CornerRadius(30.dp.toPx()))
    var y = t + 3f
    while (y < t + sh) { drawLine(Color(0x14000000), Offset(l + 6f, y), Offset(l + sw - 6f, y), 1.5f); y += 4.dp.toPx() }
    softEllipse(Offset(w / 2f, h * 0.86f), w * 0.4f, h * 0.06f, Color(0x22FFB060))
}

/** PLEX: a private screening vault; warm light falling on a wall of your own films. */
fun DrawScope.drawVault() {
    val w = size.width; val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFF0F0B05), Ft.Void)))
    softEllipse(Offset(w * 0.76f, h * 0.42f), w * 0.34f, h * 0.5f, Color(0x2EFFB547))
    for (i in 0..7) {
        val x = w * (0.08f + i * 0.12f)
        drawLine(Color(0x0FFFD9A0), Offset(x, h * 0.12f), Offset(x, h * 0.88f), 1f)
    }
    softEllipse(Offset(w / 2f, h * 0.9f), w * 0.5f, h * 0.05f, Color(0x22FFB547))
}

/** VHS STORE: shelves of a late-night rental store under a red neon sign. */
fun DrawScope.drawVideoStore() {
    val w = size.width; val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFF14070A), Color(0xFF0A0506))))
    softEllipse(Offset(w * 0.5f, h * 0.06f), w * 0.4f, h * 0.12f, Color(0x55E3132B))
    for (k in 0..1) {
        val y = h * (0.52f + k * 0.28f)
        drawRect(Brush.verticalGradient(listOf(Color(0xFF3A2414), Color(0xFF1C1109)), startY = y, endY = y + h * 0.035f), Offset(w * 0.06f, y), Size(w * 0.88f, h * 0.035f))
        drawRect(Color(0x66000000), Offset(w * 0.06f, y + h * 0.035f), Size(w * 0.88f, h * 0.02f))
    }
    softEllipse(Offset(w * 0.5f, h * 0.55f), w * 0.5f, h * 0.3f, Color(0x14FF6070))
}

/** SETTINGS: a calm plane with two hairlines; nothing competes with the words. */
fun DrawScope.drawCalmPlane() {
    val w = size.width; val h = size.height
    drawRect(Brush.verticalGradient(listOf(Ft.Deep, Ft.Void)))
    drawLine(Ft.Ink.copy(alpha = 0.06f), Offset(w * 0.53f, h * 0.2f), Offset(w * 0.53f, h * 0.8f), 1f)
}
