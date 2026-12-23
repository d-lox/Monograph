package com.dlox.monograph.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.dp
import com.dlox.monograph.ui.theme.PaperPalette

/**
 * The horizontal rail and the little capsule that rides it, following the caret.
 * Drawn entirely in Canvas so it scales crisply in the editor and in previews.
 */

fun DrawScope.drawRail(
    railY: Float,
    screenWidth: Float,
    railFinish: String,
    inset: Float = 8.dp.toPx(),
) {
    val h = 9.dp.toPx()
    val capW = 15.dp.toPx()
    val capH = 21.dp.toPx()
    val startX = inset
    val endX = screenWidth - inset
    val top = railY - h / 2f

    val body = when (railFinish) {
        "brass" -> listOf(Color(0xFF3A2E17), Color(0xFFB99552), Color(0xFFE2C078), Color(0xFF7C6331), Color(0xFF2E2413))
        "silver" -> listOf(Color(0xFF4C4C4E), Color(0xFFC9C9CC), Color(0xFFF1F1F2), Color(0xFF8C8C90), Color(0xFF3C3C3E))
        else -> listOf(Color(0xFF141414), Color(0xFF4B4947), Color(0xFF6E6B67), Color(0xFF2C2A28), Color(0xFF111010))
    }
    val capColors = when (railFinish) {
        "brass" -> listOf(Color(0xFF4A3A1E), Color(0xFFD0AC66), Color(0xFF6B5226))
        "silver" -> listOf(Color(0xFF5E5E60), Color(0xFFE0E0E2), Color(0xFF7E7E82))
        else -> listOf(Color(0xFF1B1A19), Color(0xFF5A5754), Color(0xFF1F1E1D))
    }

    // soft cast shadow on the paper
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.34f),
        topLeft = Offset(startX, top + 3.5.dp.toPx()),
        size = Size(endX - startX, h),
        cornerRadius = CornerRadius(h / 2f)
    )

    drawRoundRect(
        brush = Brush.verticalGradient(body, startY = top, endY = top + h),
        topLeft = Offset(startX, top),
        size = Size(endX - startX, h),
        cornerRadius = CornerRadius(h / 2f)
    )

    // specular line
    drawLine(
        color = Color.White.copy(alpha = 0.26f),
        start = Offset(startX + 9.dp.toPx(), top + h * 0.28f),
        end = Offset(endX - 9.dp.toPx(), top + h * 0.28f),
        strokeWidth = 0.9.dp.toPx()
    )

    // end caps
    for (cx in floatArrayOf(startX, endX)) {
        val left = cx - capW / 2f
        val capTop = railY - capH / 2f
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.35f),
            topLeft = Offset(left, capTop + 2.dp.toPx()),
            size = Size(capW, capH),
            cornerRadius = CornerRadius(5.dp.toPx())
        )
        drawRoundRect(
            brush = Brush.horizontalGradient(capColors, startX = left, endX = left + capW),
            topLeft = Offset(left, capTop),
            size = Size(capW, capH),
            cornerRadius = CornerRadius(5.dp.toPx())
        )
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.22f),
            topLeft = Offset(left + capW * 0.32f, capTop + capH * 0.18f),
            size = Size(capW * 0.36f, capH * 0.64f),
            cornerRadius = CornerRadius(2.dp.toPx())
        )
    }
}

fun DrawScope.drawHammer(centerX: Float, capsuleTopY: Float, pressed: Float = 0f, scale: Float = 1f) {
    val stemW = 5.dp.toPx() * scale
    val stemH = 16.dp.toPx() * scale
    val barW = 23.dp.toPx() * scale
    val barH = 6.dp.toPx() * scale
    val shift = pressed * 4.dp.toPx() * scale
    val footY = capsuleTopY + 1.dp.toPx() * scale + shift
    val topY = footY - stemH

    // foot
    drawRoundRect(
        color = Color(0xFF2B2A29),
        topLeft = Offset(centerX - barW * 0.42f, footY - barH * 0.5f),
        size = Size(barW * 0.84f, barH * 0.7f),
        cornerRadius = CornerRadius(2.dp.toPx() * scale)
    )
    // stem
    drawRoundRect(
        brush = Brush.horizontalGradient(
            listOf(Color(0xFF3A3938), Color(0xFFBDBBB7), Color(0xFF4E4C4A)),
            startX = centerX - stemW / 2f,
            endX = centerX + stemW / 2f
        ),
        topLeft = Offset(centerX - stemW / 2f, topY),
        size = Size(stemW, stemH + 2.dp.toPx() * scale),
        cornerRadius = CornerRadius(1.5.dp.toPx() * scale)
    )
    // T bar
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.35f),
        topLeft = Offset(centerX - barW / 2f + 1.dp.toPx(), topY - barH + 1.5.dp.toPx() * scale),
        size = Size(barW, barH),
        cornerRadius = CornerRadius(2.dp.toPx() * scale)
    )
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF7E7C79), Color(0xFF322F2D)),
            startY = topY - barH,
            endY = topY
        ),
        topLeft = Offset(centerX - barW / 2f, topY - barH),
        size = Size(barW, barH),
        cornerRadius = CornerRadius(2.dp.toPx() * scale)
    )
}

fun DrawScope.drawCapsule(
    centerX: Float,
    centerY: Float,
    color: Color,
    style: String,
    scale: Float = 1f,
    night: Boolean = false,
) {
    val cw = 78.dp.toPx() * scale
    val ch = 35.dp.toPx() * scale
    val left = centerX - cw / 2f
    val top = centerY - ch / 2f
    val corner = CornerRadius(ch / 2f)

    // night: the capsule is a lamp. Its light leaves through the top lens only —
    // nothing spills out of the underside or below the capsule onto the sheet.
    if (night) {
        val lensY = top + ch * 0.02f
        val lensR = 26.dp.toPx() * scale
        clipRect(top = 0f, bottom = centerY - ch * 0.18f) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFE2B8).copy(alpha = 0.42f),
                        Color(0xFFFFB56B).copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(centerX, lensY),
                    radius = lensR
                ),
                radius = lensR,
                center = Offset(centerX, lensY)
            )
        }
    }

    // contact shadow
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.38f),
        topLeft = Offset(left + 1.dp.toPx(), top + 4.dp.toPx() * scale),
        size = Size(cw, ch),
        cornerRadius = corner
    )

    when (style) {
        "voxel" -> {
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF9A9B9C), Color(0xFF6E7072), Color(0xFF444648)),
                    startY = top, endY = top + ch
                ),
                topLeft = Offset(left, top), size = Size(cw, ch), cornerRadius = CornerRadius(6.dp.toPx() * scale)
            )
            // pixel facets
            val cols = 13
            val div = cw / cols
            for (i in 0 until cols) {
                for (j in 0 until 3) {
                    val hh = hash2(i, j, 733)
                    val a = hh.unit(1)
                    if (a > 0.45f) {
                        drawRect(
                            color = if (a > 0.72f) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.16f),
                            topLeft = Offset(left + i * div, top + ch * 0.18f + j * ch * 0.24f),
                            size = Size(div * 0.92f, ch * 0.2f)
                        )
                    }
                }
            }
            // dark slots
            for (i in 0 until 3) {
                drawRoundRect(
                    color = Color(0xFF232527),
                    topLeft = Offset(left + (11f + i * 7f) * 1.dp.toPx() * scale, centerY - 2.dp.toPx() * scale),
                    size = Size(4.dp.toPx() * scale, 4.dp.toPx() * scale),
                    cornerRadius = CornerRadius(1.dp.toPx())
                )
            }
        }
        "rock" -> {
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF4A4A4D), Color(0xFF2B2B2E), Color(0xFF1B1B1D)),
                    startY = top, endY = top + ch
                ),
                topLeft = Offset(left, top), size = Size(cw, ch), cornerRadius = corner
            )
            // speckles & fissures
            for (i in 0 until 18) {
                val hh = hash2(i, 5, 417)
                val px = left + hh.unit(1) * cw
                val py = top + hh.unit(2) * ch
                drawCircle(
                    color = if (hh.unit(3) > 0.5f) Color(0xFF6B6B70).copy(alpha = 0.5f) else Color.Black.copy(alpha = 0.35f),
                    radius = (0.6f + hh.unit(4) * 1.2f).dp.toPx() * scale,
                    center = Offset(px, py)
                )
            }
            drawLine(
                color = Color.Black.copy(alpha = 0.5f),
                start = Offset(left + cw * 0.3f, top + ch * 0.1f),
                end = Offset(left + cw * 0.42f, top + ch * 0.9f),
                strokeWidth = 1.2.dp.toPx()
            )
            for (i in 0 until 3) {
                val dot = when (i) { 0 -> Color(0xFF8FC98A); 1 -> Color(0xFFE69A5C); else -> Color(0xFF111111) }
                drawCircle(dot, 2.4.dp.toPx() * scale, Offset(left + (15f + i * 8f) * 1.dp.toPx() * scale, centerY))
            }
        }
        "glass" -> {
            val teal = Color(0xFF2F7C82)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF7EC8CB), teal, Color(0xFF164247)),
                    startY = top, endY = top + ch
                ),
                topLeft = Offset(left, top), size = Size(cw, ch), cornerRadius = corner
            )
            drawRoundRect(
                brush = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.45f), Color.Transparent),
                    start = Offset(left + cw * 0.1f, top),
                    end = Offset(left + cw * 0.5f, top + ch)
                ),
                topLeft = Offset(left + cw * 0.08f, top + ch * 0.12f),
                size = Size(cw * 0.5f, ch * 0.34f),
                cornerRadius = CornerRadius(ch * 0.17f)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.28f),
                topLeft = Offset(left + 1.dp.toPx(), top + 1.dp.toPx()),
                size = Size(cw - 2.dp.toPx(), ch - 2.dp.toPx()),
                cornerRadius = corner,
                style = Stroke(width = 1.dp.toPx())
            )
            for (i in 0 until 3) {
                val dot = when (i) { 0 -> Color(0xFF8FE0A0); 1 -> Color(0xFFFF9C6B); else -> Color(0xFF1D3B3F) }
                drawCircle(dot, 2.3.dp.toPx() * scale, Offset(left + (15f + i * 8f) * 1.dp.toPx() * scale, centerY))
            }
        }
        else -> {
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(lighten(color, 0.34f), color, darken(color, 0.24f)),
                    startY = top, endY = top + ch
                ),
                topLeft = Offset(left, top), size = Size(cw, ch), cornerRadius = corner
            )
            // three little indicator lights
            for (i in 0 until 3) {
                val dot = when (i) { 0 -> Color(0xFF86C486); 1 -> Color(0xFFE28B5C); else -> Color(0xFF4A4642) }
                drawCircle(dot, 2.3.dp.toPx() * scale, Offset(left + (15f + i * 7.5f) * 1.dp.toPx() * scale, centerY + 0.5.dp.toPx()))
            }
            // long slot
            drawRoundRect(
                color = darken(color, 0.28f).copy(alpha = 0.8f),
                topLeft = Offset(left + 40.dp.toPx() * scale, centerY - 1.4.dp.toPx() * scale),
                size = Size(24.dp.toPx() * scale, 2.8.dp.toPx() * scale),
                cornerRadius = CornerRadius(1.4.dp.toPx() * scale)
            )
        }
    }

    // top sheen & bottom shade (not for voxel)
    if (style != "voxel") {
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.36f), Color.White.copy(alpha = 0.04f)),
                startY = top + ch * 0.08f, endY = top + ch * 0.46f
            ),
            topLeft = Offset(left + cw * 0.10f, top + ch * 0.08f),
            size = Size(cw * 0.80f, ch * 0.30f),
            cornerRadius = CornerRadius(ch * 0.15f)
        )
    }
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.16f),
        topLeft = Offset(left + 1.dp.toPx(), top + ch * 0.78f),
        size = Size(cw - 2.dp.toPx(), ch * 0.22f - 1.dp.toPx()),
        cornerRadius = CornerRadius(ch * 0.24f)
    )
}

fun lighten(c: Color, amount: Float): Color = Color(
    red = (c.red + (1f - c.red) * amount).coerceIn(0f, 1f),
    green = (c.green + (1f - c.green) * amount).coerceIn(0f, 1f),
    blue = (c.blue + (1f - c.blue) * amount).coerceIn(0f, 1f),
    alpha = c.alpha
)

fun darken(c: Color, amount: Float): Color = Color(
    red = (c.red * (1f - amount)).coerceIn(0f, 1f),
    green = (c.green * (1f - amount)).coerceIn(0f, 1f),
    blue = (c.blue * (1f - amount)).coerceIn(0f, 1f),
    alpha = c.alpha
)
