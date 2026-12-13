package dk.sefblood.futuretelevision.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dk.sefblood.futuretelevision.Whisper
import dk.sefblood.futuretelevision.design.Ft
import dk.sefblood.futuretelevision.domain.Dir
import dk.sefblood.futuretelevision.domain.SpaceId
import kotlinx.coroutines.delay

/** Peripheral awareness: neighbouring spaces leak light and name into the screen edges. */
@Composable
fun BoxScope.EdgeGlimpses(space: SpaceId, edgeAhead: (Dir) -> Boolean) {
    for (dir in Dir.entries) {
        val n = space.neighbor(dir) ?: continue
        key(dir) {
        val ahead = edgeAhead(dir)
        val a by animateFloatAsState(if (ahead) 1f else 0f, tween(Ft.FOCUS_MS), label = "edge")
        val light = Ft.hue(n.hue, 0.5f, 1f)
        val bar = when (dir) {
            Dir.LEFT -> Modifier.align(Alignment.CenterStart).width(26.dp).fillMaxHeight()
                .background(Brush.horizontalGradient(listOf(light.copy(alpha = 0.08f + 0.22f * a), Color.Transparent)))
            Dir.RIGHT -> Modifier.align(Alignment.CenterEnd).width(26.dp).fillMaxHeight()
                .background(Brush.horizontalGradient(listOf(Color.Transparent, light.copy(alpha = 0.08f + 0.22f * a))))
            Dir.UP -> Modifier.align(Alignment.TopCenter).height(22.dp).fillMaxWidth()
                .background(Brush.verticalGradient(listOf(light.copy(alpha = 0.08f + 0.22f * a), Color.Transparent)))
            Dir.DOWN -> Modifier.align(Alignment.BottomCenter).height(22.dp).fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, light.copy(alpha = 0.08f + 0.22f * a))))
        }
        Box(bar)
        val color by animateColorAsState(if (ahead) Ft.Signal else Ft.InkFaint, tween(Ft.FOCUS_MS), label = "edgeText")
        val pos = when (dir) {
            Dir.LEFT -> Modifier.align(Alignment.CenterStart).padding(start = 14.dp)
                .graphicsLayer { rotationZ = -90f; translationX = -24.dp.toPx() }
            Dir.RIGHT -> Modifier.align(Alignment.CenterEnd).padding(end = 14.dp)
                .graphicsLayer { rotationZ = 90f; translationX = 24.dp.toPx() }
            Dir.UP -> Modifier.align(Alignment.TopCenter).padding(top = 12.dp)
            Dir.DOWN -> Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp)
        }
        BasicText(n.title, pos, style = Ft.Label.copy(color = color))
        }
    }
}

/** Where am I: a 3×3 constellation, bottom-right. */
@Composable
fun BoxScope.MiniMap(space: SpaceId) {
    Row(Modifier.align(Alignment.BottomEnd).padding(end = 48.dp, bottom = 40.dp), verticalAlignment = Alignment.CenterVertically) {
        BasicText(space.title, style = Ft.Label.copy(color = Ft.InkDim))
        Spacer(Modifier.width(14.dp))
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            for (r in 0..2) Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                for (c in 0..2) {
                    val here = space.col == c && space.row == r
                    Box(Modifier.size(if (here) 7.dp else 5.dp).clip(CircleShape).background(if (here) Ft.Signal else Ft.InkGhost))
                }
            }
        }
    }
}

/** Short, quiet system feedback. */
@Composable
fun BoxScope.WhisperLine(w: Whisper?) {
    var shown by remember { mutableStateOf<Whisper?>(null) }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(w) {
        if (w != null) { shown = w; visible = true; delay(2600); visible = false }
    }
    val a by animateFloatAsState(if (visible) 1f else 0f, tween(280), label = "whisper")
    val text = shown?.text ?: return
    if (a < 0.01f) return
    BasicText(
        text,
        Modifier.align(Alignment.BottomCenter).padding(bottom = 64.dp)
            .graphicsLayer { alpha = a; translationY = (1f - a) * 12.dp.toPx() }
            .clip(RoundedCornerShape(50)).background(Color(0xCC0B101C))
            .padding(horizontal = 26.dp, vertical = 11.dp),
        style = Ft.Body.copy(color = Ft.Ink, fontSize = 18.sp), maxLines = 1, overflow = TextOverflow.Ellipsis,
    )
}

@Composable
fun SpaceHeader(space: SpaceId, modifier: Modifier = Modifier) {
    Column(modifier.padding(start = 64.dp, top = 44.dp)) {
        BasicText(space.title, style = Ft.Display)
        if (space.tagline.isNotEmpty()) BasicText(space.tagline, style = Ft.Body)
    }
}

@Composable
fun ProtoTag(modifier: Modifier = Modifier) {
    BasicText("PROTOTYPE", modifier, style = Ft.Label.copy(color = Ft.Signal.copy(alpha = 0.85f), fontSize = 13.sp))
}
