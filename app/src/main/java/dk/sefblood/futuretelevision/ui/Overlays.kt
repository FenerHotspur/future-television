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
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dk.sefblood.futuretelevision.design.Ft
import dk.sefblood.futuretelevision.domain.HorizonNav
import dk.sefblood.futuretelevision.domain.Item
import dk.sefblood.futuretelevision.ui.components.AmbientScene
import dk.sefblood.futuretelevision.ui.components.HueArt
import dk.sefblood.futuretelevision.ui.components.lift
import dk.sefblood.futuretelevision.ui.spaces.Stage
import dk.sefblood.futuretelevision.ui.spaces.greeting
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@Composable
private fun fade(visible: Boolean, ms: Int = 300) =
    animateFloatAsState(if (visible) 1f else 0f, tween(ms, easing = Ft.Glide), label = "overlay")

/** Detail: the title steps out of its wall toward you; the room darkens behind it. */
@Composable
fun BoxScope.DetailLayer(visible: Boolean, item: Item, isFavorite: Boolean, action: Int, poster: String? = null) {
    val p by fade(visible)
    if (p < 0.01f) return
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = p }.background(Color(0xF502040A)))
    Stage {
        Box(
            Modifier.fillMaxSize().graphicsLayer { alpha = p; translationY = (1f - p) * 30.dp.toPx(); val s = 0.95f + 0.05f * p; scaleX = s; scaleY = s },
        ) {
            Box(Modifier.offset(132.dp, 96.dp).width(696.dp).height(240.dp).clip(RoundedCornerShape(3.dp))) {
                HueArt(item.hue, item.id.hashCode().let { if (it < 0) -it else it }, Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC02040A)), startY = 300f)))
            }
            if (poster != null) Box(Modifier.offset(668.dp, 76.dp).width(160.dp).height(240.dp).clip(RoundedCornerShape(4.dp))) {
                dk.sefblood.futuretelevision.ui.components.RemoteImage(poster, item.hue, item.id.hashCode(), Modifier.fillMaxSize())
            }
            Column(Modifier.offset(132.dp, 350.dp).width(696.dp)) {
                if (item.prototype) BasicText("PROTOTYPE CONTENT · NO STREAM CONNECTED", style = Ft.Meta.copy(color = Ft.Light))
                BasicText(item.title.removePrefix("Continue · "), style = Ft.Headline, maxLines = 1, overflow = TextOverflow.Ellipsis)
                BasicText(listOf(item.subtitle, item.meta).filter { it.isNotBlank() }.joinToString(" · "), style = Ft.Body, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(22.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(44.dp)) {
                    HorizonNav.DETAIL_ACTIONS.forEachIndexed { i, a ->
                        val label = when (a) { "play" -> "Play"; "favorite" -> if (isFavorite) "Unfavorite" else "Favorite"; else -> "Back" }
                        val f = i == action
                        BasicText(label, Modifier.lift(f, 215f, 1.1f), style = Ft.Title.copy(color = if (f) Ft.Core else Ft.InkDim))
                    }
                }
            }
        }
    }
}

/** MENU: a context arc rises from the floor of the room — the remote's MENU key, never a sidebar. */
@Composable
fun BoxScope.MenuArc(visible: Boolean, item: Item, lite: Boolean, isFavorite: Boolean, action: Int) {
    val p by fade(visible, 260)
    if (p < 0.01f) return
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = p }.background(Brush.verticalGradient(listOf(Color(0xD902040A), Color(0xF702040A)))))
    Stage {
        BasicText(
            "ACTIONS · ${item.title.removePrefix("Continue · ").uppercase()}",
            Modifier.offset(132.dp, 236.dp).width(696.dp).graphicsLayer { alpha = p },
            style = Ft.Kicker.copy(textAlign = androidx.compose.ui.text.style.TextAlign.Center), maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        val r = 250.0
        HorizonNav.MENU_ACTIONS.forEachIndexed { i, a ->
            val ang = Math.toRadians(150.0 - i * 40.0)
            val label = when (a) {
                "home" -> "Go to NOW"; "favorite" -> if (isFavorite) "Unfavorite" else "Favorite"
                "info" -> "Info"; else -> if (lite) "Motion · Lite" else "Motion · Full"
            }
            val f = i == action
            Column(
                Modifier.offset((480 - 75 + r * cos(ang)).dp, (500 - r * sin(ang) * p).dp).width(150.dp).lift(f, 215f, 1.2f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.size(if (f) 10.dp else 6.dp).clip(CircleShape).background(if (f) Ft.Core else Ft.InkFaint))
                Spacer(Modifier.height(10.dp))
                BasicText(label, style = Ft.Title.copy(fontSize = 19.sp, color = if (f) Ft.Ink else Ft.InkDim), maxLines = 1)
            }
        }
    }
}

/** Idle: the room dissolves into the chosen ambient scene; time returns, small. */
@Composable
fun BoxScope.IdleLayer(visible: Boolean, scene: String, lite: Boolean, now: Long) {
    val p by fade(visible, 1400)
    if (p < 0.01f) return
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = p }) {
        AmbientScene(scene, animate = !lite)
        Column(Modifier.align(Alignment.TopEnd).padding(end = 96.dp, top = 64.dp), horizontalAlignment = Alignment.End) {
            BasicText(SimpleDateFormat("HH:mm", Locale.ENGLISH).format(now), style = Ft.Headline.copy(fontSize = 52.sp, color = Ft.Ink.copy(alpha = 0.9f)))
            BasicText("${greeting(now)} · press any key", style = Ft.Meta)
        }
    }
}

