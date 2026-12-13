package dk.sefblood.futuretelevision.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dk.sefblood.futuretelevision.Whisper
import dk.sefblood.futuretelevision.design.Ft
import dk.sefblood.futuretelevision.domain.SpaceId
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Where am I: a small orbit compass. Nine points on a ring-less grid; the current one is a
 * lit core, its four reachable neighbours are faint, the rest are almost gone.
 */
@Composable
fun BoxScope.Compass(space: SpaceId, camX: () -> Float, camY: () -> Float) {
    Row(Modifier.align(Alignment.BottomEnd).padding(end = 140.dp, bottom = 74.dp), verticalAlignment = Alignment.CenterVertically) {
        BasicText(space.title, Modifier.width(110.dp), style = Ft.Kicker.copy(fontSize = 12.sp, color = Ft.InkDim, textAlign = TextAlign.End), maxLines = 1)
        Spacer(Modifier.width(12.dp))
        Canvas(Modifier.size(34.dp)) {
            val step = size.width / 2f
            for (r in 0..2) for (c in 0..2) {
                val near = (kotlin.math.abs(c - space.col) + kotlin.math.abs(r - space.row)) == 1
                drawCircle(Ft.Ink.copy(alpha = if (near) 0.35f else 0.12f), 1.6.dp.toPx(), Offset(c * step, r * step))
            }
            val p = Offset(camX() * step, camY() * step)
            drawCircle(Brush.radialGradient(listOf(Ft.Light.copy(alpha = 0.6f), Color.Transparent), p, 8.dp.toPx()), 8.dp.toPx(), p)
            drawCircle(Ft.Core, 2.8.dp.toPx(), p)
            drawCircle(Ft.Light.copy(alpha = 0.25f), size.width * 0.72f, center, style = Stroke(1f))
        }
    }
}

/** Time is secondary information: one quiet line, top right of the stage. */
@Composable
fun BoxScope.StatusLine(now: Long) {
    BasicText(
        SimpleDateFormat("HH:mm", Locale.ENGLISH).format(now),
        Modifier.align(Alignment.TopEnd).padding(top = 82.dp, end = 140.dp),
        style = Ft.Title.copy(fontSize = 18.sp, color = Ft.InkDim),
    )
}

/** Short, quiet system feedback. */
@Composable
fun BoxScope.WhisperLine(w: Whisper?) {
    var shown by remember { mutableStateOf<Whisper?>(null) }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(w) {
        if (w != null) { shown = w; visible = true; kotlinx.coroutines.delay(2600); visible = false }
    }
    val a by animateFloatAsState(if (visible) 1f else 0f, tween(280), label = "whisper")
    val text = shown?.text ?: return
    if (a < 0.01f) return
    BasicText(
        text,
        Modifier.align(Alignment.BottomCenter).padding(bottom = 96.dp)
            .graphicsLayer { alpha = a; translationY = (1f - a) * 12.dp.toPx() }
            .clip(RoundedCornerShape(50)).background(Color(0xE0081024))
            .padding(horizontal = 24.dp, vertical = 10.dp),
        style = Ft.Body.copy(color = Ft.Ink, fontSize = 17.sp), maxLines = 1, overflow = TextOverflow.Ellipsis,
    )
}

/** What a neighbour shows of itself through its portal edge. */
@Composable
fun BoxScope.PortalLabel(id: SpaceId, hint: String, side: Alignment, vertical: Boolean, highlight: Float) {
    val color = Ft.Ink.copy(alpha = 0.55f + 0.45f * highlight)
    if (vertical) {
        Box(Modifier.align(side).width(96.dp).fillMaxHeight()) {
            Column(
                Modifier.align(Alignment.Center).wrapContentSize(unbounded = true)
                    .graphicsLayer { rotationZ = if (side == Alignment.CenterStart) -90f else 90f },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BasicText(id.title, style = Ft.Kicker.copy(fontSize = 22.sp, letterSpacing = 9.sp, color = color))
                BasicText(hint, Modifier.width(320.dp), style = Ft.Meta.copy(textAlign = TextAlign.Center, color = color.copy(alpha = 0.6f * color.alpha)), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    } else {
        Column(Modifier.align(side).padding(vertical = 26.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            BasicText(id.title, style = Ft.Kicker.copy(fontSize = 22.sp, letterSpacing = 9.sp, color = color))
            BasicText(hint, Modifier.width(420.dp), style = Ft.Meta.copy(textAlign = TextAlign.Center, color = color.copy(alpha = 0.6f * color.alpha)), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
