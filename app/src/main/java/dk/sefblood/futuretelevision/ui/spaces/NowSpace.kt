package dk.sefblood.futuretelevision.ui.spaces

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dk.sefblood.futuretelevision.design.Ft
import dk.sefblood.futuretelevision.ui.components.lift
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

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

/** NOW — the centre of the horizon: time, and three threads leading outward. */
@Composable
fun NowSpace(p: SpaceProps) {
    val now = rememberMinuteClock()
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.align(Alignment.TopCenter).padding(top = 70.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            BasicText(SimpleDateFormat("EEEE · d MMMM", Locale.ENGLISH).format(now).uppercase(), style = Ft.Label)
            BasicText(SimpleDateFormat("HH:mm", Locale.ENGLISH).format(now), style = Ft.Hero)
            BasicText(greeting(now), style = Ft.Body.copy(fontSize = 22.sp))
        }
        Row(
            Modifier.align(Alignment.BottomCenter).padding(bottom = 96.dp),
            horizontalArrangement = Arrangement.spacedBy(30.dp),
        ) {
            p.lane(0).forEachIndexed { i, item ->
                val f = p.focused(0, i)
                Row(Modifier.width(250.dp).height(92.dp).lift(f, item.hue), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(3.dp).fillMaxHeight().padding(vertical = 14.dp).background(Ft.hue(item.hue, 0.5f, 1f, if (f) 1f else 0.5f)))
                    Spacer(Modifier.width(16.dp))
                    Column {
                        BasicText(item.title, style = Ft.Title.copy(fontSize = 21.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.size(2.dp))
                        BasicText(item.subtitle, style = Ft.Body.copy(fontSize = 16.sp), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
