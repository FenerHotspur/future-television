package dk.sefblood.futuretelevision.design

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dk.sefblood.futuretelevision.R

/** HORIZON 0.2 design tokens: deep night field, ice-blue light, one warm exception (LIVE). */
object Ft {
    val Void = Color(0xFF02040A)
    val Deep = Color(0xFF050A18)
    val Night = Color(0xFF0B1634)
    val Ink = Color(0xFFEAF0FF)
    val InkDim = Color(0xBFEAF0FF)
    val InkFaint = Color(0x6BEAF0FF)
    val InkGhost = Color(0x24EAF0FF)
    val Light = Color(0xFF8CC0FF)   // the "signal" light of the environment
    val Core = Color(0xFFF4F9FF)
    val LiveRed = Color(0xFFFF5D62)
    val Signal = Light

    fun hue(h: Float, s: Float = 0.55f, v: Float = 0.9f, a: Float = 1f) =
        Color.hsv(((h % 360f) + 360f) % 360f, s.coerceIn(0f, 1f), v.coerceIn(0f, 1f), a.coerceIn(0f, 1f))

    val Jost = FontFamily(
        Font(R.font.jost_light, FontWeight.Light),
        Font(R.font.jost_regular, FontWeight.Normal),
        Font(R.font.jost_medium, FontWeight.Medium),
    )

    // Typography (1080p canvas = 960x540dp). One hero per screen, everything else quiet. Min 14sp.
    val Headline = TextStyle(fontFamily = Jost, fontWeight = FontWeight.Light, fontSize = 40.sp, color = Ink, letterSpacing = 0.5.sp)
    val Title = TextStyle(fontFamily = Jost, fontWeight = FontWeight.Normal, fontSize = 22.sp, color = Ink)
    val Body = TextStyle(fontFamily = Jost, fontWeight = FontWeight.Light, fontSize = 17.sp, color = InkDim)
    val Meta = TextStyle(fontFamily = Jost, fontWeight = FontWeight.Normal, fontSize = 14.sp, color = InkFaint, letterSpacing = 1.5.sp)
    val Kicker = TextStyle(fontFamily = Jost, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = InkFaint, letterSpacing = 5.sp)
    val Label = Kicker

    // TV safe area (5% overscan) and the central stage that neighbour portals never cover.
    val SafeX = 52.dp
    val SafeY = 32.dp
    val StageX = 132.dp
    val StageY = 70.dp

    val Glide = CubicBezierEasing(0.2f, 0.78f, 0.18f, 1f)
    const val TRAVEL_MS = 680
    const val TRAVEL_LITE_MS = 320
    const val FOCUS_MS = 220
}
