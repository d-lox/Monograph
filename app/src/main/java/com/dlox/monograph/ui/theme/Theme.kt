package com.dlox.monograph.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import com.dlox.monograph.R

object Mono {
    val Body = FontFamily(
        Font(R.font.courier_prime, FontWeight.Normal, FontStyle.Normal),
        Font(R.font.courier_prime_bold, FontWeight.Bold, FontStyle.Normal),
        Font(R.font.courier_prime_italic, FontWeight.Normal, FontStyle.Italic),
        Font(R.font.courier_prime_bold_italic, FontWeight.Bold, FontStyle.Italic),
    )
    val Display = FontFamily(Font(R.font.special_elite, FontWeight.Normal, FontStyle.Normal))
}

object Desk {
    val black = Color(0xFF0B0A0A)
    val charcoal = Color(0xFF141312)
    val smoke = Color(0xFF1E1C1A)
    val line = Color(0xFF34302B)
    val cream = Color(0xFFEDE5D3)
    val dim = Color(0xFF9C9486)
    val faint = Color(0xFF6B6459)
    val moss = Color(0xFF9DB38B)
    val ember = Color(0xFFE07A4A)
    val lamp = Color(0xFFFFC98A)
    val glass = Color(0xCC1A1817)
    val glassEdge = Color(0x33FFF3DC)
    val danger = Color(0xFFD9776A)
}

data class PaperPalette(
    val tone: String,
    val base: Color,
    val baseShade: Color,
    val ink: Color,
    val fiber: Color,
    val edge: Color,
    val lamp: Color,
    val dark: Boolean,
)

val PaperTones = listOf("cream", "ivory", "blue", "kraft", "smoke")
val PaperToneLabels = mapOf(
    "cream" to "Cream",
    "ivory" to "Ivory",
    "blue" to "Air Mail",
    "kraft" to "Kraft",
    "smoke" to "Smoke",
)

fun paletteFor(tone: String, night: Boolean): PaperPalette {
    if (night) {
        return PaperPalette(
            tone = "night",
            base = Color(0xFF2E2D2A),
            baseShade = Color(0xFF232220),
            ink = Color(0xFFEDE4D0),
            fiber = Color(0xFF6A6457),
            edge = Color(0xFF171614),
            lamp = Color(0xFFFFCB8C),
            dark = true,
        )
    }
    return when (tone) {
        "ivory" -> PaperPalette(tone, Color(0xFFF5F1E8), Color(0xFFE6E0D3), Color(0xFF272522), Color(0xFFA79E8C), Color(0xFFD3CCBE), Color(0xFFFFD8A4), false)
        "blue" -> PaperPalette(tone, Color(0xFFDDE7EF), Color(0xFFC8D5E0), Color(0xFF1F2B37), Color(0xFF8FA0AE), Color(0xFFB2C2CF), Color(0xFFFFD8A4), false)
        "kraft" -> PaperPalette(tone, Color(0xFFDAC6A4), Color(0xFFC7AF87), Color(0xFF2B2016), Color(0xFF9C7F55), Color(0xFFB2966C), Color(0xFFFFCF94), false)
        "smoke" -> PaperPalette(tone, Color(0xFFCCC6BA), Color(0xFFB7B0A3), Color(0xFF25221E), Color(0xFF8B8375), Color(0xFF9E978A), Color(0xFFFFD8A4), false)
        else -> PaperPalette("cream", Color(0xFFEEE8D7), Color(0xFFDFD7C3), Color(0xFF2A251F), Color(0xFF9E937A), Color(0xFFC8BFA9), Color(0xFFFFD9A0), false)
    }
}

data class InkProfile(
    val alpha: Float,
    val jitter: Float,
    val bleed: Float,
    val speckle: Float,
)

fun inkProfile(style: String, density: Float): InkProfile {
    val d = density.coerceIn(0.35f, 1f)
    val alpha = when (style) {
        "fresh" -> 0.62f + 0.34f * d
        "worn" -> 0.50f + 0.40f * d
        "clean" -> 0.72f + 0.28f * d
        else -> 0.56f + 0.40f * d
    }
    return when (style) {
        "fresh" -> InkProfile(alpha, 0.18f, 0.25f, 0.16f)
        "worn" -> InkProfile(alpha, 0.85f, 0.55f, 0.85f)
        "clean" -> InkProfile(alpha, 0.04f, 0.08f, 0.06f)
        else -> InkProfile(alpha, 0.42f, 0.38f, 0.55f)
    }
}
