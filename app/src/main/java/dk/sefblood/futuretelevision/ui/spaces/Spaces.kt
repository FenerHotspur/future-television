package dk.sefblood.futuretelevision.ui.spaces

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import dk.sefblood.futuretelevision.domain.Item
import dk.sefblood.futuretelevision.domain.ItemKind
import dk.sefblood.futuretelevision.ui.components.AmbientScene
import dk.sefblood.futuretelevision.ui.components.HueArt
import dk.sefblood.futuretelevision.ui.components.RemoteImage
import androidx.compose.foundation.layout.padding
import dk.sefblood.futuretelevision.ui.components.lift
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

// ---------- shared ----------

/** All spaces are composed on a fixed 960×540dp stage scaled to the screen: identical on 1080p and 4K. */
@Composable
fun Stage(content: @Composable BoxScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val s = min(maxWidth.value / 960f, maxHeight.value / 540f)
        Box(Modifier.requiredSize(960.dp, 540.dp).graphicsLayer { scaleX = s; scaleY = s }, content = content)
    }
}

private fun Modifier.at(x: Int, y: Int) = this.offset(x.dp, y.dp)

/** Visible slice of a long list that keeps the focused row inside the window. */
private fun <T> window(list: List<T>, focus: Int?, n: Int): Pair<Int, List<T>> {
    val start = ((focus ?: 0) - n / 2).coerceIn(0, maxOf(0, list.size - n))
    return start to list.subList(start, minOf(list.size, start + n))
}
private fun seedOf(id: String) = id.hashCode().let { if (it < 0) -it else it }
private const val SX = 132 // stage left
private const val SY = 84  // stage top

@Composable
fun rememberMinuteClock(): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) { delay(60_000 - now % 60_000 + 50); now = System.currentTimeMillis() }
    }
    return now
}

fun greeting(t: Long): String = when (Calendar.getInstance().apply { timeInMillis = t }.get(Calendar.HOUR_OF_DAY)) {
    in 5..11 -> "Good morning"
    in 12..17 -> "Good afternoon"
    in 18..22 -> "Good evening"
    else -> "Quiet hours"
}

@Composable
private fun Kicker(title: String, line: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        BasicText(title, style = Ft.Kicker.copy(color = Ft.Ink.copy(alpha = 0.8f)))
        if (line.isNotEmpty()) BasicText(line, Modifier.width(600.dp), style = Ft.Meta, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun Proto(item: Item) = if (item.prototype) "PROTOTYPE · " else ""

// ---------- NOW ----------

/** NOW: the lens. The story you are in sits inside the light; time is a quiet line, not a monument. */
@Composable
fun NowSpace(p: SpaceProps) {
    val now = rememberMinuteClock()
    val items = p.lane(0)
    val cont = items[0]
    val e = p.c.engine
    val ctx = listOfNotNull(
        p.c.favorites.size.takeIf { it > 0 }?.let { "$it favorites" },
        e.channels.size.takeIf { it > 0 }?.let { "$it channels" },
        (e.serverRecent.size).takeIf { it > 0 }?.let { "$it recently added" },
    ).joinToString(" · ")
    Stage {
        Kicker("NOW", listOf(greeting(now), SimpleDateFormat("EEEE d MMMM", Locale.ENGLISH).format(now), ctx).filter { it.isNotBlank() }.joinToString(" · "), Modifier.at(SX, SY))
        // Lens text, centred on the light band.
        Box(Modifier.at(180, 150).width(600.dp).height(170.dp).background(Brush.radialGradient(listOf(Color(0x8A02040A), Color.Transparent))))
        Column(Modifier.at(180, 168).width(600.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            BasicText(if (cont.kind == ItemKind.APP) "CONTINUE IN" else "CONTINUE WATCHING", style = Ft.Kicker.copy(color = Ft.Light))
            Spacer(Modifier.height(6.dp))
            BasicText(cont.title, style = Ft.Headline.copy(fontSize = 44.sp, textAlign = TextAlign.Center), maxLines = 1, overflow = TextOverflow.Ellipsis)
            BasicText(listOf(cont.subtitle, if (cont.prototype) "Prototype content" else cont.meta).filter { it.isNotBlank() }.joinToString(" · "), style = Ft.Body.copy(textAlign = TextAlign.Center), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        // Four threads on the floor of the room.
        Row(Modifier.at(SX, 366).width(696.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            items.forEachIndexed { i, it ->
                val f = p.focused(0, i)
                val k = when (i) { 0 -> "RESUME"; 1 -> "LIVE"; 2 -> "HOLTE STATION"; else -> "AMBIENT" }
                val v = when (i) { 0 -> if (cont.act != null) "Play now" else "Prototype title"; 1 -> if (it.kind == ItemKind.CHANNEL) it.title else it.subtitle; else -> it.subtitle }
                Column(Modifier.width(166.dp).lift(f, if (i == 1) 352f else if (i == 2) 32f else 215f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (i == 1) { Box(Modifier.size(7.dp).clip(CircleShape).background(Ft.LiveRed)); Spacer(Modifier.width(8.dp)) }
                        BasicText(k, style = Ft.Kicker.copy(fontSize = 12.sp, letterSpacing = 3.sp, color = if (f) Ft.Light else Ft.InkFaint), maxLines = 1)
                    }
                    Spacer(Modifier.height(4.dp))
                    BasicText(v, style = Ft.Title.copy(fontSize = 17.sp, textAlign = TextAlign.Center), maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

private fun ContentTitle(t: String) = t.removePrefix("Continue · ")

// ---------- WATCH ----------

/** WATCH: one dominant screen in a dark auditorium; the reel waits at its side. */
@Composable
fun WatchSpace(p: SpaceProps) {
    val cur = p.current
    val reel = p.lane(0)
    val apps = reel.count { it.kind == ItemKind.APP && it.act != null }
    Stage {
        Kicker("WATCH", "Continue watching · $apps streaming services ready", Modifier.at(SX, SY))
        Box(Modifier.at(SX, 136).width(500.dp).height(210.dp).clip(RoundedCornerShape(3.dp))) {
            HueArt(cur.hue, seedOf(cur.id), Modifier.fillMaxSize())
            if (cur.kind == ItemKind.APP) {
                Box(Modifier.fillMaxSize().background(Color(0x8802040A)))
                BasicText(cur.title, Modifier.align(Alignment.Center), style = Ft.Headline.copy(fontSize = 52.sp, letterSpacing = 2.sp))
            }
        }
        Column(Modifier.at(SX, 364).width(500.dp)) {
            BasicText(if (cur.prototype) "PROTOTYPE · ${cur.meta.uppercase()}" else cur.meta.uppercase(), style = Ft.Meta.copy(color = if (cur.act != null) Ft.Light else Ft.InkFaint), maxLines = 1)
            BasicText(cur.title, style = Ft.Headline, maxLines = 1, overflow = TextOverflow.Ellipsis)
            BasicText(cur.subtitle, style = Ft.Body, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        val (start, vis) = window(reel, p.focus?.index, 7)
        Column(Modifier.at(664, 136).width(164.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            vis.forEachIndexed { j, it ->
                val i = start + j
                if (it.kind == ItemKind.APP && (i == 0 || reel[i - 1].kind != ItemKind.APP)) BasicText("SERVICES", style = Ft.Kicker.copy(fontSize = 12.sp))
                else if (j == 0) BasicText("REEL", style = Ft.Kicker.copy(fontSize = 12.sp))
                val f = p.focused(0, i)
                Column(Modifier.fillMaxWidth().lift(f, it.hue, 0.5f)) {
                    BasicText(it.title, style = Ft.Title.copy(fontSize = 16.sp, color = if (f) Ft.Ink else if (it.act != null || it.prototype) Ft.InkDim else Ft.InkFaint), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (it.kind == ItemKind.APP) BasicText(it.subtitle.uppercase(), style = Ft.Meta.copy(fontSize = 11.sp, color = if (it.act != null) Ft.Light else Ft.InkFaint), maxLines = 1)
                    else Box(Modifier.fillMaxWidth().height(2.dp).background(Ft.InkGhost)) {
                        Box(Modifier.fillMaxWidth(0.15f + (seedOf(it.id) % 70) / 100f).fillMaxHeight().background(if (f) Ft.Light else Ft.InkFaint))
                    }
                }
            }
        }
    }
}

// ---------- LIVE ----------

/** LIVE: sources on the left; the broadcast dial (drawn by the atmosphere) tells the present minute. */
@Composable
fun LiveSpace(p: SpaceProps) {
    val probe = p.c.probe
    val now = rememberMinuteClock()
    Stage {
        Kicker("LIVE", if (p.c.engine.channels.isNotEmpty()) "${p.c.engine.channels.size} channels from your playlists · ${p.c.probe?.inputs?.size ?: 0} TV inputs" else "Your playlists and TV inputs · nothing is simulated", Modifier.at(SX, SY))
        val (start, vis) = window(p.lane(0), p.focus?.index, 4)
        Column(Modifier.at(SX, 146).width(300.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            vis.forEachIndexed { j, it ->
                val i = start + j
                val f = p.focused(0, i)
                Row(Modifier.fillMaxWidth().lift(f, if (it.prototype) 210f else 352f, 0.5f), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(if (it.act != null || it.kind == ItemKind.LIVE_SOURCE) Ft.LiveRed else Ft.InkFaint))
                    Spacer(Modifier.width(14.dp))
                    Column {
                        BasicText(it.title, style = Ft.Title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        BasicText(listOf(it.subtitle, it.meta).filter { s -> s.isNotBlank() }.joinToString(" · "), style = Ft.Meta, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        // Dial centre (atmosphere draws the dial at 0.69w, 0.5h = 662, 270).
        Column(Modifier.at(562, 236).width(200.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            BasicText(SimpleDateFormat("HH:mm", Locale.ENGLISH).format(now), style = Ft.Headline.copy(fontSize = 36.sp))
            BasicText("ON AIR · NOW", style = Ft.Kicker.copy(color = Ft.LiveRed, fontSize = 12.sp))
        }
        Column(Modifier.at(SX, 420).width(380.dp)) {
            val cur = p.current
            BasicText(if (cur.kind == ItemKind.CHANNEL) "NOW ON ${cur.title.uppercase()}" else "TV INPUTS", style = Ft.Meta, maxLines = 1, overflow = TextOverflow.Ellipsis)
            BasicText(if (cur.kind == ItemKind.CHANNEL) cur.subtitle else (probe?.summary ?: "Scanning TV inputs…"), style = Ft.Body, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

// ---------- DISCOVER ----------

private val bodies = listOf(232 to 306, 362 to 276, 482 to 320, 612 to 222, 742 to 300)

/** DISCOVER: unknown stories as bodies in orbit; the focused one comes close enough to see. */
@Composable
fun DiscoverSpace(p: SpaceProps) {
    val signals = p.lane(0)
    val moods = p.lane(1)
    val cur = p.current
    Stage {
        Kicker("DISCOVER", "Signals from outside your usual orbit", Modifier.at(SX, SY))
        Column(Modifier.at(SX, 142).width(420.dp)) {
            BasicText(if (p.focus?.lane == 1) "FILTER" else "${Proto(cur)}${cur.meta.uppercase()}", style = Ft.Meta.copy(color = Ft.Light), maxLines = 1)
            BasicText(cur.title, style = Ft.Headline.copy(fontSize = 34.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
            BasicText(if (p.focus?.lane == 1) cur.meta else cur.subtitle, style = Ft.Body, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        signals.forEachIndexed { i, it ->
            val f = p.focused(0, i)
            val d by animateFloatAsState(if (f) 1f else 0f, tween(Ft.FOCUS_MS, easing = Ft.Glide), label = "body")
            val (x, y) = bodies[i % bodies.size]
            val size = 40f + 56f * d
            Box(
                Modifier.at(x - 48, y - 48).size(96.dp).graphicsLayer {
                    val s = size / 96f; scaleX = s; scaleY = s; alpha = 0.6f + 0.4f * d
                }.clip(CircleShape),
            ) { HueArt(it.hue, seedOf(it.id), Modifier.fillMaxSize()) }
            if (d > 0.05f) Box(Modifier.at(x - 70, y + 54).width(140.dp).height(2.dp).graphicsLayer { alpha = d }
                .background(Brush.horizontalGradient(listOf(Color.Transparent, Ft.Core, Color.Transparent))))
        }
        Row(Modifier.at(SX, 412).width(696.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            moods.forEachIndexed { i, it ->
                val f = p.focused(1, i)
                BasicText(it.title.uppercase(), Modifier.lift(f, 215f, 0.6f), style = Ft.Kicker.copy(fontSize = 13.sp, letterSpacing = 3.sp, color = if (f) Ft.Core else Ft.InkDim))
            }
        }
    }
}

// ---------- LIBRARY ----------

/** LIBRARY: three strata of an archive, each line a slit of light. */
@Composable
fun LibrarySpace(p: SpaceProps) {
    val total = p.spec.lanes.sumOf { l -> l.items.count { it.actionable } }
    Stage {
        Kicker("LIBRARY", "$total kept · stored on this TV only", Modifier.at(SX, SY))
        Row(Modifier.at(SX, 150).width(696.dp), horizontalArrangement = Arrangement.spacedBy(36.dp)) {
            p.spec.lanes.forEachIndexed { li, lane ->
                val active = p.focus?.lane == li
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    BasicText(lane.label.uppercase(), style = Ft.Kicker.copy(color = if (active) Ft.Light else Ft.InkFaint))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Brush.horizontalGradient(listOf(if (active) Ft.Light else Ft.InkGhost, Color.Transparent))))
                    lane.items.take(5).forEachIndexed { i, it ->
                        val f = p.focused(li, i)
                        Row(Modifier.fillMaxWidth().lift(f, 215f, 0.5f), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.width(3.dp).height(30.dp).background(if (it.actionable) Ft.hue(it.hue, 0.4f, 1f, if (f) 1f else 0.5f) else Ft.InkGhost))
                            Spacer(Modifier.width(12.dp))
                            Column {
                                BasicText(it.title, style = Ft.Title.copy(fontSize = 18.sp, color = if (it.actionable) Ft.Ink else Ft.InkFaint), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                BasicText(it.meta.ifBlank { it.subtitle }, style = Ft.Meta, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------- GAMES ----------

/** GAMES: cartridges standing on an arena ring; the ring turns to bring the focused one forward. */
@Composable
fun GamesSpace(p: SpaceProps) {
    val items = p.lane(0)
    val cur = p.current
    val fIndex = p.focus?.index ?: 0
    val turn by animateFloatAsState(fIndex.toFloat(), tween(420, easing = Ft.Glide), label = "ring")
    Stage {
        Kicker("GAMES", "Local first · cloud only when a service is connected", Modifier.at(SX, SY))
        Column(Modifier.at(SX, 140).width(360.dp)) {
            BasicText(cur.subtitle, style = Ft.Title, maxLines = 1)
            BasicText(cur.meta, style = Ft.Meta.copy(color = if (cur.meta.startsWith("PROTOTYPE")) Ft.Light else Ft.InkFaint), maxLines = 2)
        }
        val cx = 480f; val baseY = 410f; val rx = 300f
        items.forEachIndexed { i, it ->
            val a = (i - turn) * 0.62f
            val depth = cos(a) // 1 = front
            if (depth > -0.1f) {
                val x = cx + rx * sin(a)
                val s = 0.62f + 0.38f * ((depth + 1f) / 2f)
                val front = abs(i - turn) < 0.5f
                Box(
                    Modifier.at((x - 40).toInt(), (baseY - 200).toInt()).width(80.dp).height(200.dp)
                        .graphicsLayer {
                            scaleX = s; scaleY = s; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                            alpha = (0.35f + 0.65f * depth).coerceIn(0f, 1f)
                        }
                        .lift(front && p.focus != null, 172f, 0.6f)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Brush.verticalGradient(listOf(Ft.hue(it.hue - 30f, 0.45f, 0.55f), Ft.hue(it.hue - 30f, 0.55f, 0.14f), Color(0xFF060A0E)))),
                ) {
                    BasicText(
                        it.title.uppercase().take(13),
                        Modifier.align(Alignment.Center).wrapContentSize(unbounded = true).graphicsLayer { rotationZ = -90f },
                        style = Ft.Kicker.copy(color = Ft.Ink, fontSize = 16.sp),
                    )
                }
            }
        }
    }
}

// ---------- AMBIENT ----------

/** AMBIENT: the room itself becomes the content; the choice is four small lenses. */
@Composable
fun AmbientSpace(p: SpaceProps) {
    Stage {
        Kicker("AMBIENT", "Scenes for the room when idle · ambient video below", Modifier.at(SX, SY))
        Row(Modifier.at(SX, 436).width(696.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            p.lane(1).forEachIndexed { i, it ->
                val f = p.focused(1, i)
                BasicText(it.title.uppercase(), Modifier.lift(f, it.hue, 0.6f), style = Ft.Kicker.copy(fontSize = 12.sp, letterSpacing = 3.sp, color = if (f) Ft.Core else Ft.InkDim), maxLines = 1)
            }
        }
        Row(Modifier.at(SX, 250).width(696.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            p.lane(0).forEachIndexed { i, it ->
                val f = p.focused(0, i)
                Column(Modifier.width(140.dp).lift(f, it.hue, 1.1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(64.dp).clip(CircleShape)) { AmbientScene(it.id, animate = false) }
                    Spacer(Modifier.height(10.dp))
                    BasicText(it.title, style = Ft.Title.copy(fontSize = 17.sp), maxLines = 1)
                    BasicText(it.meta.uppercase(), style = Ft.Meta.copy(fontSize = 12.sp, color = if (it.meta == "Active") Ft.Light else Ft.InkFaint), maxLines = 1)
                }
            }
        }
    }
}

// ---------- HOLTE STATION ----------

/** HOLTE STATION: your own station, glowing on a phosphor screen; HORIZON opens it and (if paired) tunes it. */
@Composable
fun HolteSpace(p: SpaceProps) {
    val e = p.c.engine
    val h = e.holte
    val list = p.lane(0)
    Stage {
        Kicker("HOLTE STATION", when {
            !e.holteInstalled -> "Not installed on this TV"
            h == null -> "Installed · opens at its last channel"
            else -> "Connected to Holte Station's remote · ${h.channels.size} channels"
        }, Modifier.at(SX, SY))
        val (start, vis) = window(list, p.focus?.index, 5)
        Column(Modifier.at(SX, 136).width(330.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            vis.forEachIndexed { j, it ->
                val i = start + j
                val f = p.focused(0, i)
                Column(Modifier.fillMaxWidth().lift(f, 32f, 0.5f)) {
                    BasicText(it.title, style = Ft.Title.copy(fontSize = if (i == 0) 24.sp else 19.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    BasicText(it.subtitle, style = Ft.Meta.copy(color = if (f) Color(0xFFFFC890) else Ft.InkFaint), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        // Inside the phosphor screen drawn by the atmosphere (0.56w..0.88w, 0.2h..0.64h).
        Column(Modifier.at(556, 130).width(282.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            BasicText(if (h?.on == true) (h.no ?: "--") else "HS", style = Ft.Headline.copy(fontSize = 54.sp, color = Color(0xFFFFD9A8)))
            BasicText(h?.name ?: "Holte Station", style = Ft.Title.copy(color = Color(0xFFFFE6C8), textAlign = TextAlign.Center), maxLines = 1, overflow = TextOverflow.Ellipsis)
            BasicText(h?.now ?: (if (e.holteInstalled) "Press OK to switch on" else "Not installed"), style = Ft.Meta.copy(color = Color(0xB3FFE6C8), textAlign = TextAlign.Center), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        BasicText(
            if (e.config.holteKey == null) "Channel jumps need Holte Station's 4-digit remote code in horizon.txt" else "Paired · HORIZON can tune Holte Station",
            Modifier.at(SX, 446).width(696.dp), style = Ft.Meta, maxLines = 1,
        )
    }
}

// ---------- SETTINGS ----------

/** SETTINGS: words on a calm plane; the right side explains the focused control. */
@Composable
fun SettingsSpace(p: SpaceProps) {
    val cur = p.current
    Stage {
        Kicker("SETTINGS", "Sources · motion · idle — OK changes a setting", Modifier.at(SX, SY))
        val (start, vis) = window(p.lane(0), p.focus?.index, 5)
        Column(Modifier.at(SX, 140).width(380.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            vis.forEachIndexed { j, it ->
                val i = start + j
                val f = p.focused(0, i)
                Column(Modifier.fillMaxWidth().lift(f, 215f, 0.4f)) {
                    BasicText(it.title, style = Ft.Title, maxLines = 1)
                    BasicText(it.subtitle, style = Ft.Meta.copy(color = if (f) Ft.Light else Ft.InkFaint), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Column(Modifier.at(540, 150).width(288.dp)) {
            BasicText(cur.title.uppercase(), style = Ft.Kicker)
            Spacer(Modifier.height(10.dp))
            BasicText(cur.subtitle, style = Ft.Body.copy(color = Ft.Ink, fontSize = 17.sp), maxLines = 3, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(8.dp))
            BasicText(cur.meta, style = Ft.Body.copy(fontSize = 16.sp), maxLines = 4)
        }
    }
}

// ---------- PLEX ----------

/** PLEX: your server as a screening vault — sections, titles, and the poster of what you are about to play. */
@Composable
fun PlexSpace(p: SpaceProps) {
    val px = p.c.engine.plex
    Stage {
        if (px == null) {
            Kicker("PLEX", "Not linked · uses Plex's own sign-in", Modifier.at(SX, SY))
            val code = p.c.plexLink
            Column(Modifier.at(SX, 150).width(696.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                BasicText(if (code != null) "ENTER THIS CODE AT PLEX.TV/LINK" else "LINK YOUR PLEX MEDIA SERVER", style = Ft.Kicker.copy(color = Color(0xFFFFC86A)))
                Spacer(Modifier.height(12.dp))
                BasicText(code ?: "OK", Modifier.lift(p.focused(0, 0), 38f, 1.2f), style = Ft.Headline.copy(fontSize = if (code != null) 88.sp else 56.sp, letterSpacing = 12.sp, color = Ft.Core))
                Spacer(Modifier.height(14.dp))
                BasicText(if (code != null) "Waiting for plex.tv … HORIZON finds your server by itself" else "Press OK to get a code. Nothing to type on the TV.", style = Ft.Body.copy(textAlign = TextAlign.Center))
            }
            return@Stage
        }
        Kicker("PLEX", "${px.server} · ${px.items.values.sumOf { it.size }} titles · ${px.onDeck.size} to continue", Modifier.at(SX, SY))
        val secs = p.lane(0)
        val titles = p.lane(1)
        val (s0, sv) = window(secs, p.focus?.takeIf { it.lane == 0 }?.index ?: p.c.plexSection, 7)
        Column(Modifier.at(SX, 140).width(160.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            sv.forEachIndexed { j, it ->
                val i = s0 + j
                val f = p.focused(0, i); val sel = i == p.c.plexSection
                Column(Modifier.fillMaxWidth().lift(f, 38f, 0.4f)) {
                    BasicText(it.title, style = Ft.Title.copy(fontSize = 17.sp, color = if (sel) Color(0xFFFFD9A0) else Ft.InkDim), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    BasicText(it.subtitle, style = Ft.Meta.copy(fontSize = 12.sp), maxLines = 1)
                }
            }
        }
        val (t0, tv) = window(titles, p.focus?.takeIf { it.lane == 1 }?.index ?: 0, 8)
        Column(Modifier.at(312, 140).width(300.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            tv.forEachIndexed { j, it ->
                val i = t0 + j
                val f = p.focused(1, i)
                Column(Modifier.fillMaxWidth().lift(f, 38f, 0.4f)) {
                    BasicText(it.title, style = Ft.Title.copy(fontSize = 17.sp, color = if (f) Ft.Ink else Ft.InkDim), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    BasicText(it.subtitle, style = Ft.Meta.copy(fontSize = 12.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        val cur = if (p.focus?.lane == 1) p.current else titles.first()
        val meta = px.find(cur.id.removePrefix("plex:"))
        Box(Modifier.at(650, 124).width(178.dp).height(267.dp).clip(RoundedCornerShape(4.dp))) {
            RemoteImage(px.poster(meta?.thumb), cur.hue, seedOf(cur.id), Modifier.fillMaxSize())
        }
        Column(Modifier.at(620, 398).width(208.dp), horizontalAlignment = Alignment.End) {
            BasicText(cur.title, style = Ft.Title.copy(fontSize = 18.sp, textAlign = TextAlign.End), maxLines = 1, overflow = TextOverflow.Ellipsis)
            BasicText(cur.meta.ifBlank { cur.subtitle }, style = Ft.Meta.copy(fontSize = 12.sp, textAlign = TextAlign.End), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (meta != null && meta.offset > 0 && meta.duration > 0) Box(Modifier.padding(top = 6.dp).width(120.dp).height(2.dp).background(Ft.InkGhost)) {
                Box(Modifier.fillMaxWidth(meta.offset.toFloat() / meta.duration).fillMaxHeight().background(Color(0xFFFFC86A)))
            }
        }
    }
}

// ---------- VHS STORE ----------

/** VHS STORE: your Plex films as tapes on the shelves of a late-night rental store, aisle by genre. */
@Composable
fun VhsSpace(p: SpaceProps) {
    val px = p.c.engine.plex
    val neon = Color(0xFFFF3B4E)
    Stage {
        Kicker("VHS STORE", if (px == null) "Link Plex to fill the shelves" else "${px.movies.size} tapes · open late", Modifier.at(SX, SY))
        BasicText("VIDEO STORE", Modifier.at(380, 86).width(300.dp), style = Ft.Kicker.copy(fontSize = 22.sp, letterSpacing = 10.sp, color = neon, textAlign = TextAlign.Center))
        val aisles = p.lane(0)
        val (a0, av) = window(aisles, p.focus?.takeIf { it.lane == 0 }?.index ?: p.c.vhsAisle, 6)
        Row(Modifier.at(SX, 132).width(696.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            av.forEachIndexed { j, it ->
                val i = a0 + j
                val f = p.focused(0, i); val sel = i == p.c.vhsAisle
                BasicText(
                    if (it.id == "vhs_holte") "HOLTE STATION ▸" else it.title.uppercase(), Modifier.lift(f, 355f, 0.6f),
                    style = Ft.Kicker.copy(fontSize = 12.sp, letterSpacing = 3.sp, color = if (f) Ft.Core else if (sel) neon else Ft.InkDim), maxLines = 1,
                )
            }
        }
        if (aisles.size == 2 && px == null) {
            BasicText(p.c.plexLink?.let { "Plex code: $it · enter at plex.tv/link" } ?: "Press OK on the first item to link Plex", Modifier.at(SX, 300).width(696.dp), style = Ft.Body.copy(textAlign = TextAlign.Center))
            return@Stage
        }
        val tapes = if (p.spec.lanes.size > 1) p.lane(1) else emptyList()
        val tf = p.focus?.takeIf { it.lane == 1 }?.index
        val (t0, tv) = window(tapes, tf ?: 0, 18)
        Row(Modifier.at(SX + 8, 161).width(680.dp).height(120.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
            tv.forEachIndexed { j, it ->
                val i = t0 + j
                val f = p.focused(1, i)
                Box(
                    Modifier.width(28.dp).height((104 + (seedOf(it.id) % 3) * 6).dp)
                        .graphicsLayer { translationY = if (f) -18.dp.toPx() else 0f }
                        .clip(RoundedCornerShape(2.dp))
                        .background(Brush.horizontalGradient(listOf(Ft.hue(it.hue, 0.6f, if (f) 0.85f else 0.45f), Ft.hue(it.hue, 0.6f, if (f) 0.55f else 0.25f)))),
                ) {
                    BasicText(it.title.uppercase().take(18), Modifier.align(Alignment.Center).wrapContentSize(unbounded = true).graphicsLayer { rotationZ = -90f },
                        style = Ft.Kicker.copy(fontSize = 9.sp, letterSpacing = 1.sp, color = Ft.Ink.copy(alpha = if (f) 1f else 0.7f)), maxLines = 1)
                }
            }
        }
        val cur = tapes.getOrNull(tf ?: 0) ?: return@Stage
        val meta = px?.find(cur.id.removePrefix("plex:"))
        Box(Modifier.at(SX, 288).width(96.dp).height(144.dp).clip(RoundedCornerShape(3.dp))) {
            RemoteImage(px?.poster(meta?.thumb, 200, 300), cur.hue, seedOf(cur.id), Modifier.fillMaxSize())
        }
        Column(Modifier.at(SX + 116, 300).width(560.dp)) {
            BasicText(if (tf != null) "ON THE COUNTER" else "TOP OF THE SHELF", style = Ft.Kicker.copy(fontSize = 12.sp, color = neon))
            BasicText(cur.title, style = Ft.Headline.copy(fontSize = 32.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
            BasicText(listOf(cur.subtitle, cur.meta).filter { it.isNotBlank() }.joinToString(" · "), style = Ft.Body, maxLines = 1, overflow = TextOverflow.Ellipsis)
            BasicText(meta?.summary ?: "", style = Ft.Meta.copy(fontSize = 13.sp, letterSpacing = 0.5.sp), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}
