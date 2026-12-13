package dk.sefblood.futuretelevision.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import dk.sefblood.futuretelevision.data.ContentRepository
import dk.sefblood.futuretelevision.design.Ft
import kotlin.math.sin

/**
 * Presence focus: the object moves toward the viewer, brightens, and a horizon streak of
 * light (the same motif as the NOW lens) ignites beneath it. No rectangles, no borders.
 */
@Composable
fun Modifier.lift(focused: Boolean, hue: Float, strength: Float = 1f, glow: Boolean = true, streak: Boolean = true): Modifier {
    val t by animateFloatAsState(if (focused) 1f else 0f, tween(Ft.FOCUS_MS, easing = Ft.Glide), label = "lift")
    val light = Ft.hue(hue, 0.35f, 1f)
    return this
        .drawBehind {
            if (t > 0.01f) {
                val w = size.width; val h = size.height
                if (glow) drawOval(
                    Brush.radialGradient(listOf(light.copy(alpha = 0.30f * t), Color.Transparent), center = Offset(w / 2f, h), radius = w * 0.6f),
                    topLeft = Offset(-w * 0.1f, h * 0.55f), size = Size(w * 1.2f, h * 0.9f),
                )
                if (streak) {
                    val y = h + 9.dp.toPx(); val half = w * 0.55f * t
                    drawLine(
                        Brush.horizontalGradient(listOf(Color.Transparent, Ft.Light.copy(alpha = 0.9f * t), Ft.Core.copy(alpha = t), Ft.Light.copy(alpha = 0.9f * t), Color.Transparent), startX = w / 2f - half, endX = w / 2f + half),
                        Offset(w / 2f - half, y), Offset(w / 2f + half, y), strokeWidth = 1.6.dp.toPx(),
                    )
                    drawOval(
                        Brush.radialGradient(listOf(Ft.Light.copy(alpha = 0.35f * t), Color.Transparent), center = Offset(w / 2f, y), radius = half.coerceAtLeast(1f)),
                        topLeft = Offset(w / 2f - half, y - 6.dp.toPx()), size = Size(half * 2f, 12.dp.toPx()),
                    )
                }
            }
        }
        .graphicsLayer {
            val s = 1f + 0.07f * t * strength
            scaleX = s; scaleY = s
            translationY = -8.dp.toPx() * t * strength
            alpha = 0.55f + 0.45f * t
            compositingStrategy = CompositingStrategy.ModulateAlpha
        }
}

private fun ridge(seed: Int, i: Int): Float =
    (0.5f + 0.25f * sin(i * 0.9f + seed) + 0.25f * sin(i * 0.37f + seed * 1.7f)).coerceIn(0f, 1f)

/** Procedural cinematic frame for prototype titles: sky, layered ridges, a light source and its reflection. */
@Composable
fun HueArt(hue: Float, seed: Int, modifier: Modifier = Modifier) {
    Spacer(modifier.drawWithCache { onDrawBehind { drawHueArt(hue, seed) } })
}

fun DrawScope.drawHueArt(hue: Float, seed: Int, drift: Float = 0f) {
    val w = size.width; val h = size.height
    val hy = h * (0.6f + (seed % 4) * 0.025f)
    drawRect(Brush.verticalGradient(listOf(Ft.hue(hue, 0.6f, 0.08f), Ft.hue(hue + 8f, 0.55f, 0.28f), Ft.hue(hue + 28f, 0.35f, 0.72f)), endY = hy))
    val sx = w * (0.28f + ((seed * 37) % 44) / 100f) + drift * w * 0.03f
    val sy = hy - h * 0.1f
    drawCircle(Brush.radialGradient(listOf(Ft.hue(hue + 30f, 0.25f, 1f, 0.9f), Color.Transparent), Offset(sx, sy), h * 0.7f), h * 0.7f, Offset(sx, sy))
    drawCircle(Ft.hue(hue + 30f, 0.12f, 1f), h * 0.055f, Offset(sx, sy))
    for (layer in 0..1) {
        val p = Path()
        val amp = h * (0.07f + layer * 0.07f)
        p.moveTo(0f, hy)
        val steps = 28
        for (i in 0..steps) {
            val x = w * i / steps
            p.lineTo(x, hy - amp * ridge(seed + layer * 11, i + layer * 5))
        }
        p.lineTo(w, hy); p.close()
        drawPath(p, Ft.hue(hue + layer * 6f, 0.5f, if (layer == 0) 0.26f else 0.12f, 0.95f))
    }
    drawRect(Brush.verticalGradient(listOf(Ft.hue(hue, 0.55f, 0.1f), Ft.hue(hue, 0.6f, 0.03f)), startY = hy, endY = h), Offset(0f, hy), Size(w, h - hy))
    for (i in 1..6) {
        val y = hy + (h - hy) * i / 7f; val half = w * 0.12f / (1f + i * 0.5f)
        drawLine(Ft.hue(hue + 30f, 0.2f, 1f, 0.45f / i), Offset(sx - half, y), Offset(sx + half, y), 2f)
    }
}

/** The world behind all panels: a dark floor, a distant horizon glow. Parallax on the camera. */
@Composable
fun GlobalBackdrop(cam: () -> Offset, lite: Boolean) {
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width; val h = size.height
        val c = cam()
        val nx = if (lite) 0f else c.x - 1f
        val ny = if (lite) 0f else c.y - 1f
        drawRect(Brush.verticalGradient(listOf(Ft.Void, Ft.Deep, Ft.Void)))
        val hy = h * 0.62f - ny * h * 0.05f
        val hx = w * 0.5f - nx * w * 0.06f
        drawOval(Brush.radialGradient(listOf(Ft.Light.copy(alpha = 0.10f), Color.Transparent), Offset(hx, hy), w * 0.55f), Offset(hx - w * 0.7f, hy - h * 0.3f), Size(w * 1.4f, h * 0.6f))
        drawLine(Brush.horizontalGradient(listOf(Color.Transparent, Ft.Light.copy(alpha = 0.25f), Color.Transparent)), Offset(0f, hy), Offset(w, hy), 1.dp.toPx())
    }
}

/** Calm, low-brightness environments for AMBIENT and idle. Drift is a slow 24 s breath. */
@Composable
fun AmbientScene(sceneId: String, animate: Boolean, modifier: Modifier = Modifier) {
    val scene = ContentRepository.scenes.firstOrNull { it.id == sceneId } ?: ContentRepository.scenes.first()
    val drift: State<Float>? = if (animate) {
        rememberInfiniteTransition(label = "amb").animateFloat(0f, 1f, infiniteRepeatable(tween(24000, easing = LinearEasing), RepeatMode.Reverse), label = "drift")
    } else null
    Canvas(modifier.fillMaxSize()) {
        val d = drift?.value ?: 0.5f
        val w = size.width; val h = size.height; val hue = scene.hue
        when (scene.id) {
            "rain" -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF03060E), Ft.hue(hue, 0.6f, 0.22f))))
                for (i in 0 until 18) {
                    val x = ((i * 173) % 100) / 100f * w; val y = h * (0.42f + ((i * 61) % 50) / 100f)
                    val r = h * (0.03f + (i % 4) * 0.016f)
                    val c = if (i % 4 == 0) Color(0xFFFFD7A8) else Ft.hue(hue + i * 7f, 0.5f, 1f)
                    drawCircle(Brush.radialGradient(listOf(c.copy(alpha = 0.22f), Color.Transparent), Offset(x, y), r), r, Offset(x, y))
                }
                for (i in 0 until 44) {
                    val x = (((i * 89) % 100) / 100f * w + d * w * 0.02f) % w
                    val y0 = ((i * 47) % 100) / 100f * h
                    drawLine(Ft.Ink.copy(alpha = 0.05f), Offset(x, y0), Offset(x, y0 + h * 0.12f), 1.2f)
                }
            }
            "paper" -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF14110D), Color(0xFF29211A), Color(0xFF100D0A))))
                val lx = w * (0.35f + d * 0.1f)
                drawOval(Brush.radialGradient(listOf(Color(0x40FFE7C2), Color.Transparent), Offset(lx, h * 0.45f), w * 0.4f), Offset(lx - w * 0.45f, h * 0.05f), Size(w * 0.9f, h * 0.8f))
            }
            "water" -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF02070A), Ft.hue(hue, 0.6f, 0.16f), Color(0xFF020506))))
                val hy = h * 0.5f
                drawLine(Ft.Ink.copy(alpha = 0.18f), Offset(0f, hy), Offset(w, hy), 1f)
                for (i in 0 until 7) {
                    val p = (i / 7f + d) % 1f
                    val rw = w * (0.05f + p * 0.9f); val rh = h * (0.01f + p * 0.12f)
                    drawOval(Ft.hue(hue, 0.3f, 1f, 0.16f * (1f - p)), Offset(w * 0.5f - rw / 2f, h * 0.7f - rh / 2f), Size(rw, rh), style = Stroke(1.2f))
                }
            }
            else -> { // dusk
                drawRect(Brush.verticalGradient(listOf(Color(0xFF050818), Color(0xFF1C1736), Ft.hue(hue, 0.65f, 0.5f), Color(0xFF050407))))
                val sx = w * (0.32f + d * 0.36f); val hy = h * 0.68f
                drawCircle(Brush.radialGradient(listOf(Color(0x99FFC98A), Color.Transparent), Offset(sx, hy), w * 0.3f), w * 0.3f, Offset(sx, hy))
                drawRect(Color(0xF0050407), Offset(0f, hy), Size(w, h - hy))
                drawLine(Color(0x80FFC98A), Offset(0f, hy), Offset(w, hy), 1.2f)
                for (i in 1..6) {
                    val y = hy + (h - hy) * i / 7f; val half = w * 0.14f / i
                    drawLine(Color(0xFFFFC98A).copy(alpha = 0.3f / i), Offset(sx - half, y), Offset(sx + half, y), 2f)
                }
            }
        }
    }
}
