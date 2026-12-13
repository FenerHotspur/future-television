@file:Suppress("UnusedImport")
package dk.sefblood.futuretelevision.ui.spaces

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dk.sefblood.futuretelevision.design.Ft
import dk.sefblood.futuretelevision.domain.SpaceId
import dk.sefblood.futuretelevision.ui.components.AmbientScene
import dk.sefblood.futuretelevision.ui.components.HueArt
import dk.sefblood.futuretelevision.ui.components.ProtoTag
import dk.sefblood.futuretelevision.ui.components.SpaceHeader
import dk.sefblood.futuretelevision.ui.components.lift
import java.text.SimpleDateFormat
import java.util.Locale

private fun seedOf(id: String) = id.hashCode().let { if (it < 0) -it else it }

/** WATCH — a cinema stage: one title fills the room, the reel waits at the side. */
@Composable
fun WatchSpace(p: SpaceProps) {
    val cur = p.current
    Box(Modifier.fillMaxSize()) {
        SpaceHeader(SpaceId.WATCH)
        Row(Modifier.fillMaxSize().padding(start = 64.dp, end = 64.dp, top = 150.dp, bottom = 70.dp)) {
            Box(Modifier.weight(0.63f).fillMaxHeight()) {
                Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(6.dp))) {
                    HueArt(cur.hue, seedOf(cur.id), Modifier.fillMaxSize())
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xD904060B)), startY = 160f)))
                    Column(Modifier.align(Alignment.BottomStart).padding(24.dp)) {
                        if (cur.prototype) ProtoTag()
                        BasicText(cur.title, style = Ft.Title.copy(fontSize = 34.sp))
                        BasicText(cur.subtitle, style = Ft.Body)
                        BasicText(cur.meta.uppercase(), style = Ft.Label)
                    }
                }
            }
            Spacer(Modifier.width(40.dp))
            Column(Modifier.weight(0.37f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                p.lane(0).forEachIndexed { i, it ->
                    val f = p.focused(0, i)
                    Row(Modifier.fillMaxWidth().height(46.dp).lift(f, it.hue, 0.6f), verticalAlignment = Alignment.CenterVertically) {
                        BasicText("%02d".format(i + 1), Modifier.width(40.dp), style = Ft.Label.copy(color = if (f) Ft.Signal else Ft.InkFaint))
                        Column(Modifier.weight(1f)) {
                            BasicText(it.title, style = Ft.Title.copy(fontSize = 20.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Box(Modifier.padding(top = 5.dp).fillMaxWidth().height(2.dp).background(Ft.InkGhost)) {
                                Box(Modifier.fillMaxWidth(0.15f + (seedOf(it.id) % 70) / 100f).fillMaxHeight().background(Ft.hue(it.hue, 0.5f, 1f, 0.8f)))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** LIVE — a time ribbon over the sources this TV actually reports. */
@Composable
fun LiveSpace(p: SpaceProps) {
    val probe = p.c.probe
    val now = rememberMinuteClock()
    Box(Modifier.fillMaxSize()) {
        SpaceHeader(SpaceId.LIVE)
        // Time ribbon
        Box(Modifier.fillMaxWidth().padding(start = 64.dp, end = 64.dp, top = 150.dp).height(28.dp)) {
            Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(1.dp).background(Ft.InkGhost))
            val half = 30 * 60_000L
            val base = now - now % half
            Row(Modifier.fillMaxWidth()) {
                for (k in 0..4) BasicText(SimpleDateFormat("HH:mm", Locale.ENGLISH).format(base + k * half), Modifier.weight(1f), style = Ft.Label)
            }
            val frac = ((now - base).toFloat() / (half * 5)).coerceIn(0f, 1f)
            Box(Modifier.fillMaxWidth(frac.coerceAtLeast(0.001f)).align(Alignment.BottomStart).height(2.dp).background(Ft.Signal))
        }
        Row(Modifier.fillMaxSize().padding(start = 64.dp, end = 64.dp, top = 206.dp, bottom = 80.dp)) {
            Column(Modifier.weight(0.55f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                p.lane(0).forEachIndexed { i, it ->
                    val f = p.focused(0, i)
                    Row(Modifier.fillMaxWidth().height(60.dp).lift(f, it.hue, 0.6f), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(if (it.prototype) Ft.InkGhost else Ft.hue(it.hue, 0.6f, 1f)))
                        Spacer(Modifier.width(18.dp))
                        Column {
                            BasicText(it.title, style = Ft.Title.copy(fontSize = 22.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            BasicText(listOf(it.subtitle, it.meta).filter { s -> s.isNotBlank() }.joinToString(" · "), style = Ft.Body.copy(fontSize = 16.sp), maxLines = 1)
                        }
                    }
                }
            }
            Spacer(Modifier.width(48.dp))
            Column(Modifier.weight(0.45f)) {
                BasicText("DEVICE CHECK", style = Ft.Label)
                Spacer(Modifier.height(10.dp))
                BasicText(probe?.summary ?: "Scanning TV inputs…", style = Ft.Title.copy(fontSize = 22.sp))
                Spacer(Modifier.height(12.dp))
                BasicText("Inputs reported: ${probe?.inputs?.size ?: "–"}", style = Ft.Body)
                BasicText("EPG permission: ${when (probe?.epgPermission) { true -> "granted"; false -> "not granted"; null -> "–" }}", style = Ft.Body)
                Spacer(Modifier.height(16.dp))
                BasicText("Channels appear here only when this TV allows TvProvider access, or when you add an M3U list. Nothing is simulated.", style = Ft.Body.copy(fontSize = 16.sp, color = Ft.InkFaint))
            }
        }
    }
}

/** DISCOVER — a constellation on an arc; the focused signal steps forward. */
@Composable
fun DiscoverSpace(p: SpaceProps) {
    val signals = p.lane(0)
    val moods = p.lane(1)
    val cur = p.current
    Box(Modifier.fillMaxSize()) {
        SpaceHeader(SpaceId.DISCOVER)
        Row(Modifier.fillMaxWidth().padding(horizontal = 80.dp).padding(top = 150.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            signals.forEachIndexed { i, it ->
                val mid = (signals.size - 1) / 2f
                val dy = ((i - mid) * (i - mid) * 14f).dp
                val f = p.focused(0, i)
                Box(Modifier.offset(y = dy).size(124.dp).lift(f, it.hue, 1.6f).clip(CircleShape)) {
                    HueArt(it.hue, seedOf(it.id), Modifier.fillMaxSize())
                }
            }
        }
        Column(Modifier.align(Alignment.Center).padding(top = 150.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (p.focus?.lane == 1) {
                BasicText(cur.title, style = Ft.Title)
                BasicText(cur.meta, style = Ft.Body)
            } else {
                if (cur.prototype) ProtoTag()
                BasicText(cur.title, style = Ft.Title.copy(fontSize = 32.sp))
                BasicText(cur.subtitle, style = Ft.Body)
            }
        }
        Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 74.dp), horizontalArrangement = Arrangement.spacedBy(46.dp)) {
            moods.forEachIndexed { i, it ->
                val f = p.focused(1, i)
                BasicText(it.title, Modifier.lift(f, it.hue, 0.8f), style = Ft.Title.copy(fontSize = 22.sp, color = if (f) Ft.Signal else Ft.InkDim))
            }
        }
    }
}

/** LIBRARY — three quiet shelves. */
@Composable
fun LibrarySpace(p: SpaceProps) {
    Box(Modifier.fillMaxSize()) {
        SpaceHeader(SpaceId.LIBRARY)
        Row(Modifier.fillMaxSize().padding(start = 64.dp, end = 64.dp, top = 160.dp, bottom = 80.dp), horizontalArrangement = Arrangement.spacedBy(44.dp)) {
            p.spec.lanes.forEachIndexed { li, lane ->
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BasicText(lane.label.uppercase(), style = Ft.Label.copy(color = if (p.focus?.lane == li) Ft.Signal else Ft.InkFaint))
                    Spacer(Modifier.height(6.dp))
                    lane.items.take(6).forEachIndexed { i, it ->
                        val f = p.focused(li, i)
                        Column(Modifier.fillMaxWidth().lift(f, it.hue, 0.6f)) {
                            BasicText(it.title, style = Ft.Title.copy(fontSize = 21.sp, color = if (it.actionable) Ft.Ink else Ft.InkFaint), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            BasicText(it.meta.ifBlank { it.subtitle }, style = Ft.Body.copy(fontSize = 15.sp), maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

/** GAMES — cartridge spines; honest about what is local, what needs a service. */
@Composable
fun GamesSpace(p: SpaceProps) {
    val cur = p.current
    Box(Modifier.fillMaxSize()) {
        SpaceHeader(SpaceId.GAMES)
        Row(Modifier.align(Alignment.Center).padding(bottom = 30.dp), horizontalArrangement = Arrangement.spacedBy(26.dp), verticalAlignment = Alignment.Bottom) {
            p.lane(0).forEachIndexed { i, it ->
                val f = p.focused(0, i)
                Box(
                    Modifier.width(88.dp).height(250.dp).lift(f, it.hue, 1.3f).clip(RoundedCornerShape(5.dp))
                        .background(Brush.verticalGradient(listOf(Ft.hue(it.hue, 0.55f, 0.55f), Ft.hue(it.hue, 0.6f, 0.14f), Color(0xFF080B12)))),
                ) {
                    BasicText(
                        it.title.uppercase(),
                        Modifier.align(Alignment.Center).wrapContentSize(unbounded = true).graphicsLayer { rotationZ = -90f },
                        style = Ft.Label.copy(color = Ft.Ink, fontSize = 17.sp, letterSpacing = 5.sp),
                    )
                }
            }
        }
        Column(Modifier.align(Alignment.BottomCenter).padding(bottom = 72.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            BasicText(cur.subtitle, style = Ft.Title.copy(fontSize = 24.sp))
            BasicText(cur.meta, style = Ft.Body.copy(color = if (cur.meta.startsWith("PROTOTYPE")) Ft.Signal else Ft.InkDim))
        }
    }
}

/** AMBIENT — the room itself becomes the content. */
@Composable
fun AmbientSpace(p: SpaceProps) {
    val cur = p.current
    Box(Modifier.fillMaxSize()) {
        AmbientScene(cur.id, animate = p.focus != null && !p.lite)
        SpaceHeader(SpaceId.AMBIENT)
        Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 78.dp), horizontalArrangement = Arrangement.spacedBy(40.dp)) {
            p.lane(0).forEachIndexed { i, it ->
                val f = p.focused(0, i)
                Column(Modifier.lift(f, it.hue, 1.2f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(84.dp).clip(CircleShape)) { AmbientScene(it.id, animate = false) }
                    Spacer(Modifier.height(10.dp))
                    BasicText(it.title, style = Ft.Body.copy(color = Ft.Ink, fontSize = 17.sp))
                    BasicText(it.meta, style = Ft.Label.copy(fontSize = 12.sp, color = if (it.meta == "Active") Ft.Signal else Ft.InkFaint))
                }
            }
        }
    }
}

/** MY SPACE — personal, local-first tokens. */
@Composable
fun MySpace(p: SpaceProps) {
    val cur = p.current
    Box(Modifier.fillMaxSize()) {
        SpaceHeader(SpaceId.MYSPACE)
        Row(Modifier.align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(54.dp)) {
            p.lane(0).forEachIndexed { i, it ->
                val f = p.focused(0, i)
                Column(Modifier.width(140.dp).lift(f, it.hue, 1.2f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(104.dp).clip(CircleShape)
                            .background(Brush.radialGradient(listOf(Ft.hue(it.hue, 0.45f, 0.75f), Ft.hue(it.hue, 0.6f, 0.12f)))),
                    ) {
                        BasicText(it.title.take(1), Modifier.align(Alignment.Center), style = Ft.Display.copy(letterSpacing = 0.sp))
                    }
                    Spacer(Modifier.height(12.dp))
                    BasicText(it.title, style = Ft.Title.copy(fontSize = 20.sp), textAlign = TextAlign.Center)
                    BasicText(it.subtitle, style = Ft.Body.copy(fontSize = 16.sp))
                }
            }
        }
        BasicText(cur.meta, Modifier.align(Alignment.BottomCenter).padding(bottom = 78.dp), style = Ft.Body)
    }
}

/** SETTINGS — a calm list with an explanation pane. */
@Composable
fun SettingsSpace(p: SpaceProps) {
    val cur = p.current
    Box(Modifier.fillMaxSize()) {
        SpaceHeader(SpaceId.SETTINGS)
        Row(Modifier.fillMaxSize().padding(start = 64.dp, end = 64.dp, top = 170.dp, bottom = 80.dp)) {
            Column(Modifier.weight(0.55f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                p.lane(0).forEachIndexed { i, it ->
                    val f = p.focused(0, i)
                    Row(Modifier.fillMaxWidth().height(54.dp).lift(f, it.hue, 0.5f), verticalAlignment = Alignment.CenterVertically) {
                        BasicText(it.title, Modifier.weight(1f), style = Ft.Title.copy(fontSize = 23.sp))
                        BasicText(it.subtitle, Modifier.weight(1f), style = Ft.Body.copy(color = if (f) Ft.Signal else Ft.InkDim, fontSize = 17.sp), textAlign = TextAlign.End, maxLines = 2)
                    }
                }
            }
            Spacer(Modifier.width(56.dp))
            Column(Modifier.weight(0.45f).padding(top = 6.dp)) {
                BasicText(cur.title.uppercase(), style = Ft.Label)
                Spacer(Modifier.height(10.dp))
                BasicText(cur.meta, style = Ft.Body.copy(fontSize = 21.sp, color = Ft.Ink))
                Spacer(Modifier.height(10.dp))
                BasicText("OK changes the setting.", style = Ft.Body.copy(fontSize = 16.sp, color = Ft.InkFaint))
            }
        }
    }
}
