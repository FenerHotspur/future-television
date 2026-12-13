package dk.sefblood.futuretelevision.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dk.sefblood.futuretelevision.design.Ft
import dk.sefblood.futuretelevision.domain.HorizonNav
import dk.sefblood.futuretelevision.domain.Item
import dk.sefblood.futuretelevision.ui.components.AmbientScene
import dk.sefblood.futuretelevision.ui.components.HueArt
import dk.sefblood.futuretelevision.ui.components.ProtoTag
import dk.sefblood.futuretelevision.ui.components.lift
import dk.sefblood.futuretelevision.ui.spaces.greeting
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@Composable
private fun fade(visible: Boolean, ms: Int = 300) =
    animateFloatAsState(if (visible) 1f else 0f, tween(ms, easing = Ft.Glide), label = "overlay")

/** Detail layer: the title steps forward out of its space; the space dims behind it. */
@Composable
fun BoxScope.DetailLayer(visible: Boolean, item: Item, isFavorite: Boolean, action: Int) {
    val p by fade(visible)
    if (p < 0.01f) return
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = p }.background(Color(0xB304060B)))
    Row(
        Modifier.align(Alignment.Center).padding(horizontal = 80.dp)
            .graphicsLayer { alpha = p; translationY = (1f - p) * 36.dp.toPx(); val s = 0.96f + 0.04f * p; scaleX = s; scaleY = s },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(380.dp).height(214.dp).clip(RoundedCornerShape(6.dp))) {
            HueArt(item.hue, item.id.hashCode().let { if (it < 0) -it else it }, Modifier.fillMaxSize())
        }
        Spacer(Modifier.width(44.dp))
        Column {
            if (item.prototype) BasicText("PROTOTYPE CONTENT · NO STREAM CONNECTED", style = Ft.Label.copy(color = Ft.Signal, fontSize = 13.sp))
            Spacer(Modifier.height(6.dp))
            BasicText(item.title, style = Ft.Title.copy(fontSize = 38.sp))
            BasicText(item.subtitle, style = Ft.Body.copy(fontSize = 21.sp))
            BasicText(item.meta.uppercase(), style = Ft.Label)
            Spacer(Modifier.height(30.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(38.dp)) {
                HorizonNav.DETAIL_ACTIONS.forEachIndexed { i, a ->
                    val label = when (a) { "play" -> "Play"; "favorite" -> if (isFavorite) "Unfavorite" else "Favorite"; else -> "Back" }
                    val f = i == action
                    BasicText(label, Modifier.lift(f, item.hue, 1.2f), style = Ft.Title.copy(fontSize = 24.sp, color = if (f) Ft.Signal else Ft.InkDim))
                }
            }
        }
    }
}

/** MENU: a context arc rises from the bottom edge — the remote's MENU key, never a sidebar. */
@Composable
fun BoxScope.MenuArc(visible: Boolean, item: Item, lite: Boolean, isFavorite: Boolean, action: Int) {
    val p by fade(visible, 260)
    if (p < 0.01f) return
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = p }.background(Color(0x9904060B)))
    BasicText(
        "ACTIONS · ${item.title.uppercase()}",
        Modifier.align(Alignment.BottomCenter).padding(bottom = 250.dp).graphicsLayer { alpha = p },
        style = Ft.Label,
    )
    val r = 230.0
    HorizonNav.MENU_ACTIONS.forEachIndexed { i, a ->
        val ang = Math.toRadians(150.0 - i * 40.0)
        val label = when (a) {
            "home" -> "Go to NOW"; "favorite" -> if (isFavorite) "Unfavorite" else "Favorite"
            "info" -> "Info"; else -> if (lite) "Motion: Lite" else "Motion: Full"
        }
        val f = i == action
        Column(
            Modifier.align(Alignment.BottomCenter)
                .offset(x = (r * cos(ang)).dp, y = (-(r * sin(ang)) * p - 40.0).dp)
                .lift(f, 40f, 1.3f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(if (f) 12.dp else 8.dp).clip(CircleShape).background(if (f) Ft.Signal else Ft.InkFaint))
            Spacer(Modifier.height(10.dp))
            BasicText(label, style = Ft.Title.copy(fontSize = 21.sp, color = if (f) Ft.Ink else Ft.InkDim))
        }
    }
}

/** Idle: NOW dissolves into the chosen ambient scene with a quiet clock. */
@Composable
fun BoxScope.IdleLayer(visible: Boolean, scene: String, lite: Boolean, now: Long) {
    val p by fade(visible, 1400)
    if (p < 0.01f) return
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = p }) {
        AmbientScene(scene, animate = !lite)
        Column(Modifier.align(Alignment.Center).padding(bottom = 60.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            BasicText(SimpleDateFormat("HH:mm", Locale.ENGLISH).format(now), style = Ft.Hero.copy(color = Ft.Ink.copy(alpha = 0.85f)))
            BasicText(greeting(now), style = Ft.Body)
        }
        BasicText("Press any key", Modifier.align(Alignment.BottomCenter).padding(bottom = 48.dp), style = Ft.Label)
    }
}

@Composable
fun BoxScope.ProtoBadge(item: Item) { if (item.prototype) ProtoTag(Modifier.align(Alignment.TopEnd).padding(top = 48.dp, end = 64.dp)) }
