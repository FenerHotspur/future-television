package dk.sefblood.futuretelevision.design

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dk.sefblood.futuretelevision.R

object Ft {
    // Colour: deep night field, one warm "signal" light. No neon.
    val Void = Color(0xFF04060B)
    val Deep = Color(0xFF0A0F1C)
    val Ink = Color(0xFFEDEFF5)
    val InkDim = Color(0xB3EDEFF5)
    val InkFaint = Color(0x59EDEFF5)
    val InkGhost = Color(0x26EDEFF5)
    val Signal = Color(0xFFFFC98A)

    fun hue(h: Float, s: Float = 0.55f, v: Float = 0.9f, a: Float = 1f) = Color.hsv(((h % 360f) + 360f) % 360f, s, v, a)

    val Jost = FontFamily(
        Font(R.font.jost_light, FontWeight.Light),
        Font(R.font.jost_regular, FontWeight.Normal),
        Font(R.font.jost_medium, FontWeight.Medium),
    )

    // Type scale for 10-foot viewing (1080p canvas = 960x540dp). Smallest text is 15sp.
    val Hero = TextStyle(fontFamily = Jost, fontWeight = FontWeight.Light, fontSize = 104.sp, color = Ink, letterSpacing = (-2).sp)
    val Display = TextStyle(fontFamily = Jost, fontWeight = FontWeight.Light, fontSize = 44.sp, color = Ink, letterSpacing = 8.sp)
    val Title = TextStyle(fontFamily = Jost, fontWeight = FontWeight.Normal, fontSize = 28.sp, color = Ink)
    val Body = TextStyle(fontFamily = Jost, fontWeight = FontWeight.Light, fontSize = 19.sp, color = InkDim)
    val Label = TextStyle(fontFamily = Jost, fontWeight = FontWeight.Medium, fontSize = 15.sp, color = InkFaint, letterSpacing = 3.sp)

    // Motion: one easing, a few purposeful durations.
    val Glide = CubicBezierEasing(0.22f, 0.8f, 0.2f, 1f)
    const val TRAVEL_MS = 620
    const val TRAVEL_LITE_MS = 320
    const val FOCUS_MS = 240
}
