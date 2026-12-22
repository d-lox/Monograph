package com.dlox.monograph.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.dlox.monograph.ui.theme.PaperPalette
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/** The signature sheet silhouette: an arch of paper with softly rounded shoulders. */
class PaperShape(private val dome: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val w = size.width
        val h = size.height
        val domePx = with(density) { dome.toPx() }.coerceAtMost(h * 0.14f)
        val r = with(density) { 26.dp.toPx() }.coerceAtMost(w * 0.12f)
        val path = Path().apply {
            moveTo(0f, h)
            lineTo(0f, domePx + r)
            cubicTo(0f, domePx + r * 0.42f, r * 0.42f, domePx, r, domePx)
            lineTo(w * 0.16f, domePx)
            cubicTo(w * 0.32f, domePx, w * 0.39f, 0f, w * 0.5f, 0f)
            cubicTo(w * 0.61f, 0f, w * 0.68f, domePx, w * 0.84f, domePx)
            lineTo(w - r, domePx)
            cubicTo(w - r * 0.42f, domePx, w, domePx + r * 0.42f, w, domePx + r)
            lineTo(w, h)
            close()
        }
        return Outline.Generic(path)
    }
}

fun Int.noise(salt: Int = 0): Int {
    var x = this + salt * -1640531527
    x = (x xor (x ushr 16)) * -2048144789
    x = (x xor (x ushr 13)) * -1028477387
    return x xor (x ushr 16)
}

fun Int.unit(salt: Int): Float {
    val v = noise(salt)
    return ((v ushr 8) and 0xFFFFFF) / 16777216f
}

fun hash2(x: Int, y: Int, seed: Int): Int {
    var h = x * 374761393 + y * 668265263 + seed * 1442695041
    h = (h xor (h ushr 13)) * 1274126177
    return h xor (h ushr 16)
}

/**
 * Procedural paper: grain, fibres, cloudy marks, lamp pool, edge vignette and
 * curved-sheet shading. Everything is derived from a seed so it never flickers.
 */
@Composable
fun PaperTexture(
    modifier: Modifier = Modifier,
    palette: PaperPalette,
    seed: Int = 11,
    lampIntensity: Float = 0.8f,
    curved: Boolean = true,
) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        drawRect(
            brush = Brush.verticalGradient(
                0.0f to palette.base,
                0.55f to lerpColor(palette.base, palette.baseShade, 0.45f),
                1.0f to palette.baseShade,
                startY = 0f,
                endY = h
            )
        )

        // Big soft marks in the pulp
        for (i in 0 until 5) {
            val hh = hash2(i, 7, seed)
            val cx = hh.unit(1) * w
            val cy = hh.unit(2) * h
            val rad = max(w, h) * (0.16f + hh.unit(3) * 0.22f)
            val tone = if (hh.unit(4) < 0.5f) palette.fiber else Color.White
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(tone.copy(alpha = 0.055f), tone.copy(alpha = 0.015f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = rad
                ),
                radius = rad,
                center = Offset(cx, cy)
            )
        }

        // Lamp pool from above
        if (lampIntensity > 0.01f) {
            val a = (0.22f * lampIntensity).coerceIn(0f, 0.4f)
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.lamp.copy(alpha = a),
                        palette.lamp.copy(alpha = a * 0.4f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, -h * 0.06f),
                    radius = h * 0.95f
                )
            )
        }

        // Grain & fibres on a deterministic grid
        val cell = 13.dp.toPx()
        val nx = (w / cell).toInt() + 1
        val ny = (h / cell).toInt() + 1
        val grainAlpha = if (palette.dark) 1.35f else 1f
        for (iy in 0 until ny) {
            for (ix in 0 until nx) {
                val hh = hash2(ix, iy, seed)
                val r1 = hh.unit(1)
                if (r1 < 0.52f) {
                    val px = (ix + hh.unit(2)) * cell
                    val py = (iy + hh.unit(3)) * cell
                    val rr = (0.35f + hh.unit(4) * 1.05f).dp.toPx()
                    val dark = hh.unit(5) < 0.58f
                    val col = if (dark) palette.fiber else Color.White
                    val alpha = (if (dark) 0.10f + hh.unit(6) * 0.20f else 0.10f + hh.unit(6) * 0.26f) * grainAlpha
                    drawCircle(col.copy(alpha = alpha.coerceAtMost(0.5f)), rr, Offset(px, py))
                }
                if (r1 > 0.925f) {
                    val px = (ix + hh.unit(7)) * cell
                    val py = (iy + hh.unit(8)) * cell
                    val len = (2f + hh.unit(9) * 6f).dp.toPx()
                    val ang = hh.unit(10) * 6.2831f
                    drawLine(
                        color = palette.fiber.copy(alpha = 0.10f + hh.unit(11) * 0.14f),
                        start = Offset(px, py),
                        end = Offset(px + cos(ang) * len, py + sin(ang) * len),
                        strokeWidth = 0.7.dp.toPx()
                    )
                }
            }
        }

        // Curved sheet shading: rolled light at the top, weight at the bottom
        if (curved) {
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to Color.White.copy(alpha = 0.12f),
                    0.10f to Color.Transparent,
                    0.52f to palette.edge.copy(alpha = 0.08f),
                    0.78f to Color.Transparent,
                    1.0f to palette.edge.copy(alpha = 0.16f),
                    startY = 0f,
                    endY = h
                )
            )
            drawRect(
                brush = Brush.horizontalGradient(
                    0.0f to palette.edge.copy(alpha = 0.20f),
                    0.07f to Color.Transparent,
                    0.93f to Color.Transparent,
                    1.0f to palette.edge.copy(alpha = 0.20f),
                    startX = 0f,
                    endX = w
                )
            )
        }

        // Edge vignette
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, Color.Transparent, palette.edge.copy(alpha = 0.24f)),
                center = Offset(w * 0.5f, h * 0.42f),
                radius = max(w, h) * 0.80f
            )
        )
    }
}

/** A textured sheet with the signature arch. Content is placed on top. */
@Composable
fun PaperSheet(
    modifier: Modifier = Modifier,
    palette: PaperPalette,
    curved: Boolean = true,
    seed: Int = 11,
    lampIntensity: Float = 0.8f,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = remember(curved) { PaperShape(if (curved) 20.dp else 0.dp) }
    Box(
        modifier = modifier
            .clip(shape)
            .background(palette.base)
    ) {
        PaperTexture(
            modifier = Modifier.matchParentSize(),
            palette = palette,
            seed = seed,
            lampIntensity = lampIntensity,
            curved = curved
        )
        content()
    }
}

fun lerpColor(a: Color, b: Color, t: Float): Color {
    val k = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * k,
        green = a.green + (b.green - a.green) * k,
        blue = a.blue + (b.blue - a.blue) * k,
        alpha = a.alpha + (b.alpha - a.alpha) * k
    )
}

/** Dark desk backdrop with a warm pool of light behind the sheet. */
@Composable
fun DeskBackdrop(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier = modifier.background(Color(0xFF0C0B0B))) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF2A2118), Color(0xFF151210), Color(0xFF0A0909)),
                    center = Offset(w * 0.5f, h * 0.30f),
                    radius = max(w, h) * 0.95f
                )
            )
            // faint horizontal plank grain on the desk
            val cell = 18.dp.toPx()
            val rows = (h / cell).toInt() + 1
            for (r in 0 until rows) {
                val hh = hash2(r, 3, 91)
                if (hh.unit(1) < 0.4f) {
                    val y = (r + hh.unit(2)) * cell
                    val x0 = hh.unit(3) * w
                    val len = (0.2f + hh.unit(4) * 0.7f) * w
                    drawLine(
                        color = Color.White.copy(alpha = 0.018f),
                        start = Offset(x0, y),
                        end = Offset(x0 + len, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }
            }
        }
        content()
    }
}
