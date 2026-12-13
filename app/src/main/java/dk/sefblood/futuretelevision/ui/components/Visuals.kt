package dk.sefblood.futuretelevision.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import dk.sefblood.futuretelevision.data.ContentRepository
import dk.sefblood.futuretelevision.design.Ft

/**
 * Focus without borders: the element rises toward the viewer, brightens,
 * and a pool of its own light gathers beneath it.
 */
@Composable
fun Modifier.lift(focused: Boolean, hue: Float, strength: Float = 1f, glow: Boolean = true): Modifier {
    val t by animateFloatAsState(if (focused) 1f else 0f, tween(Ft.FOCUS_MS, easing = Ft.Glide), label = "lift")
    val light = Ft.hue(hue, 0.4f, 1f)
    return this
        .drawBehind {
            if (glow && t > 0.01f) {
                val w = size.width; val h = size.height
                drawOval(
                    Brush.radialGradient(
                        listOf(light.copy(alpha = 0.34f * t), Color.Transparent),
                        center = Offset(w / 2f, h * 0.98f), radius = w * 0.62f,
                    ),
                    topLeft = Offset(-w * 0.15f, h * 0.62f), size = Size(w * 1.3f, h * 0.72f),
                )
            }
        }
        .graphicsLayer {
            val s = 1f + 0.065f * t * strength
            scaleX = s; scaleY = s
            translationY = -9.dp.toPx() * t * strength
            alpha = 0.58f + 0.42f * t
            compositingStrategy = CompositingStrategy.ModulateAlpha
        }
}

/** Procedural "frame" art for prototype titles: a horizon, a light source, its reflection. */
@Composable
fun HueArt(hue: Float, seed: Int, modifier: Modifier = Modifier) {
    Canvas(modifier) { drawHueArt(hue, seed) }
}

fun DrawScope.drawHueArt(hue: Float, seed: Int) {
    val w = size.width; val h = size.height
    drawRect(Brush.verticalGradient(listOf(Ft.hue(hue, 0.55f, 0.16f), Ft.hue(hue + 18f, 0.6f, 0.46f), Ft.hue(hue - 8f, 0.6f, 0.1f))))
    val hy = h * (0.55f + (seed % 5) * 0.035f)
    val sx = w * (0.22f + ((seed * 37) % 56) / 100f)
    val r = h * 0.6f
    drawCircle(Brush.radialGradient(listOf(Ft.hue(hue + 20f, 0.35f, 1f, 0.85f), Color.Transparent), center = Offset(sx, hy), radius = r), r, Offset(sx, hy))
    drawCircle(Ft.hue(hue + 20f, 0.18f, 1f), h * 0.065f, Offset(sx, hy - h * 0.045f))
    drawRect(Ft.hue(hue, 0.6f, 0.07f, 0.88f), topLeft = Offset(0f, hy), size = Size(w, h - hy))
    drawLine(Ft.hue(hue + 20f, 0.3f, 1f, 0.65f), Offset(0f, hy), Offset(w, hy), strokeWidth = 1.5f)
    for (i in 1..4) {
        val y = hy + (h - hy) * i / 5f
        val half = w * (0.11f - i * 0.018f)
        drawLine(Ft.hue(hue + 20f, 0.3f, 1f, 0.5f / i), Offset(sx - half, y), Offset(sx + half, y), strokeWidth = 2f)
    }
}

/** Screen-fixed atmospheric field. Layers move at different speeds with the camera (parallax). */
@Composable
fun Backdrop(cam: () -> Offset, screen: Size, tint: State<Color>, lite: Boolean) {
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width; val h = size.height
        val c = cam()
        // Camera is (0,0) at NOW; ranges ±1 screen.
        val nx = if (lite) 0f else (c.x + screen.width) / screen.width
        val ny = if (lite) 0f else (c.y + screen.height) / screen.height
        drawRect(Brush.verticalGradient(listOf(Ft.Void, Ft.Deep, Color(0xFF070A13))))
        val hy = h * 0.66f + ny * h * 0.06f
        val col = tint.value
        // Far light pool (slow layer)
        drawCircle(Brush.radialGradient(listOf(col.copy(alpha = 0.10f), Color.Transparent), center = Offset(w * 0.18f + nx * w * 0.05f, h * 0.22f), radius = w * 0.35f), w * 0.35f, Offset(w * 0.18f + nx * w * 0.05f, h * 0.22f))
        // Horizon light (mid layer)
        val hx = w * 0.5f + nx * w * 0.12f
        drawOval(
            Brush.radialGradient(listOf(col.copy(alpha = 0.26f), Color.Transparent), center = Offset(hx, hy), radius = w * 0.5f),
            topLeft = Offset(hx - w * 0.6f, hy - h * 0.42f), size = Size(w * 1.2f, h * 0.84f),
        )
        drawLine(
            Brush.horizontalGradient(listOf(Color.Transparent, Ft.Signal.copy(alpha = 0.42f), Color.Transparent), startX = hx - w * 0.55f, endX = hx + w * 0.55f),
            Offset(0f, hy), Offset(w, hy), strokeWidth = 1.2.dp.toPx(),
        )
        // Near layer: ripples on the "floor", fastest parallax = depth.
        val rx = w * 0.5f + nx * w * 0.22f
        for (i in 1..5) {
            val rw = w * (0.22f + 0.2f * i); val rh = 7.dp.toPx() * i * i * 0.55f
            drawOval(
                Ft.Ink.copy(alpha = 0.075f / i), topLeft = Offset(rx - rw / 2f, hy + 4.dp.toPx() * i * i - rh / 2f),
                size = Size(rw, rh), style = Stroke(1f),
            )
        }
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
                drawRect(Brush.verticalGradient(listOf(Color(0xFF05080F), Ft.hue(hue, 0.5f, 0.2f))))
                for (i in 0 until 16) {
                    val x = ((i * 173) % 100) / 100f * w; val y = h * (0.45f + ((i * 61) % 45) / 100f)
                    val r = h * (0.03f + (i % 4) * 0.015f)
                    val c = if (i % 3 == 0) Ft.Signal else Ft.hue(hue + i * 9f, 0.5f, 1f)
                    drawCircle(Brush.radialGradient(listOf(c.copy(alpha = 0.22f), Color.Transparent), Offset(x, y), r), r, Offset(x, y))
                }
                for (i in 0 until 40) {
                    val x = (((i * 89) % 100) / 100f * w + d * w * 0.02f) % w
                    val y0 = ((i * 47) % 100) / 100f * h
                    drawLine(Ft.Ink.copy(alpha = 0.05f), Offset(x, y0), Offset(x, y0 + h * 0.12f), 1.2f)
                }
            }
            "paper" -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF17130E), Color(0xFF2B231A), Color(0xFF120F0B))))
                val lx = w * (0.35f + d * 0.1f)
                drawOval(Brush.radialGradient(listOf(Color(0x40FFE7C2), Color.Transparent), Offset(lx, h * 0.45f), w * 0.4f), Offset(lx - w * 0.45f, h * 0.05f), Size(w * 0.9f, h * 0.8f))
            }
            "water" -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF03080A), Ft.hue(hue, 0.6f, 0.16f), Color(0xFF020506))))
                val hy = h * 0.5f
                drawLine(Ft.Ink.copy(alpha = 0.18f), Offset(0f, hy), Offset(w, hy), 1f)
                for (i in 0 until 7) {
                    val p = (i / 7f + d) % 1f
                    val rw = w * (0.05f + p * 0.9f); val rh = h * (0.01f + p * 0.12f)
                    drawOval(Ft.hue(hue, 0.3f, 1f, 0.16f * (1f - p)), Offset(w * 0.5f - rw / 2f, h * 0.7f - rh / 2f), Size(rw, rh), style = Stroke(1.2f))
                }
            }
            else -> { // dusk
                drawRect(Brush.verticalGradient(listOf(Color(0xFF070A1C), Color(0xFF2A1830), Ft.hue(hue, 0.7f, 0.55f), Color(0xFF060507)), startY = 0f, endY = h))
                val sx = w * (0.32f + d * 0.36f); val hy = h * 0.68f
                drawCircle(Brush.radialGradient(listOf(Color(0x99FFC98A), Color.Transparent), Offset(sx, hy), w * 0.3f), w * 0.3f, Offset(sx, hy))
                drawRect(Color(0xF0050407), Offset(0f, hy), Size(w, h - hy))
                drawLine(Ft.Signal.copy(alpha = 0.5f), Offset(0f, hy), Offset(w, hy), 1.2f)
                for (i in 1..6) {
                    val y = hy + (h - hy) * i / 7f; val half = w * 0.14f / i
                    drawLine(Ft.Signal.copy(alpha = 0.3f / i), Offset(sx - half, y), Offset(sx + half, y), 2f)
                }
            }
        }
    }
}
