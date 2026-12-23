package com.dlox.monograph.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dlox.monograph.ui.theme.Desk
import com.dlox.monograph.ui.theme.Mono
import com.dlox.monograph.ui.theme.PaperPalette
import com.dlox.monograph.ui.theme.paletteFor

enum class Glyph {
    Back, Plus, Search, Settings, Share, Trash, Close, Check, Sun, Paper, Ink, Sound,
    Restore, Pin, Book, More, Feather, Moon, Download, Edit, Info, ChevronRight, ChevronLeft
}

@Composable
fun GlyphIcon(
    glyph: Glyph,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    stroke: Float = 1.7f,
) {
    Canvas(modifier.size(size)) {
        val s = this.size.minDimension / 24f
        drawGlyph(glyph, tint, s, stroke)
    }
}

fun DrawScope.drawGlyph(glyph: Glyph, tint: Color, s: Float, stroke: Float = 1.7f) {
    val w = stroke * s
    fun line(x1: Float, y1: Float, x2: Float, y2: Float, color: Color = tint) =
        drawLine(color, Offset(x1 * s, y1 * s), Offset(x2 * s, y2 * s), w, StrokeCap.Round)
    fun poly(vararg pts: Float, color: Color = tint, close: Boolean = false, fill: Boolean = false) {
        val p = Path()
        var i = 0
        while (i < pts.size) {
            val x = pts[i] * s; val y = pts[i + 1] * s
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
            i += 2
        }
        if (close) p.close()
        if (fill) drawPath(p, color) else drawPath(p, color, style = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
    fun circle(cx: Float, cy: Float, r: Float, color: Color = tint, filled: Boolean = false) {
        if (filled) drawCircle(color, r * s, Offset(cx * s, cy * s))
        else drawCircle(color, r * s, Offset(cx * s, cy * s), style = Stroke(w))
    }

    when (glyph) {
        Glyph.Back -> { line(15f, 4.5f, 7.5f, 12f); line(7.5f, 12f, 15f, 19.5f) }
        Glyph.Plus -> { line(12f, 5f, 12f, 19f); line(5f, 12f, 19f, 12f) }
        Glyph.Search -> { circle(10.8f, 10.8f, 6.2f); line(15.4f, 15.4f, 20f, 20f) }
        Glyph.Settings -> {
            line(4f, 7f, 20f, 7f); circle(9f, 7f, 2.3f, filled = false)
            line(4f, 12f, 20f, 12f); circle(15f, 12f, 2.3f)
            line(4f, 17f, 20f, 17f); circle(7f, 17f, 2.3f)
        }
        Glyph.Share -> {
            line(12f, 15.5f, 12f, 4f); poly(8f, 8f, 12f, 4f, 16f, 8f)
            poly(5f, 13.5f, 5f, 20f, 19f, 20f, 19f, 13.5f)
        }
        Glyph.Trash -> {
            line(5f, 7f, 19f, 7f); poly(9f, 7f, 9f, 4f, 15f, 4f, 15f, 7f)
            poly(6.8f, 7f, 8f, 20f, 16f, 20f, 17.2f, 7f)
            line(10f, 10.5f, 10f, 16.5f); line(14f, 10.5f, 14f, 16.5f)
        }
        Glyph.Close -> { line(6f, 6f, 18f, 18f); line(18f, 6f, 6f, 18f) }
        Glyph.Check -> poly(5f, 12.5f, 10f, 17.5f, 19f, 7f)
        Glyph.Sun -> {
            circle(12f, 12f, 4.2f)
            for (i in 0 until 8) {
                val a = i * Math.PI / 4.0
                line(
                    12f + (6.6 * Math.cos(a)).toFloat(), 12f + (6.6 * Math.sin(a)).toFloat(),
                    12f + (9.6 * Math.cos(a)).toFloat(), 12f + (9.6 * Math.sin(a)).toFloat()
                )
            }
        }
        Glyph.Moon -> {
            val p = Path().apply {
                moveTo(15f * s, 4f * s)
                cubicTo(8f * s, 5f * s, 5f * s, 12f * s, 8.5f * s, 17f * s)
                cubicTo(11f * s, 20.5f * s, 16f * s, 20f * s, 19.5f * s, 16.5f * s)
                cubicTo(13f * s, 17.5f * s, 9f * s, 11f * s, 15f * s, 4f * s)
                close()
            }
            drawPath(p, tint, style = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        Glyph.Paper -> {
            poly(6f, 3.5f, 14f, 3.5f, 19f, 8.5f, 19f, 20.5f, 6f, 20.5f, close = true)
            poly(14f, 3.5f, 14f, 8.5f, 19f, 8.5f)
            line(9f, 12f, 16f, 12f); line(9f, 15f, 16f, 15f); line(9f, 18f, 13f, 18f)
        }
        Glyph.Ink -> {
            poly(5f, 19f, 7.5f, 12.5f, 15.5f, 4.5f, 19.5f, 8.5f, 11.5f, 16.5f, close = true)
            line(13f, 7f, 17f, 11f)
            drawCircle(tint, 1.5f * s, Offset(8.2f * s, 15.8f * s))
        }
        Glyph.Feather -> {
            poly(5f, 19f, 7f, 13.5f, 16f, 5f, 19f, 8f, 10.5f, 17f, close = true)
            line(5f, 19f, 13f, 11f)
            line(11f, 13f, 15f, 14f)
        }
        Glyph.Sound -> {
            poly(3.5f, 9.5f, 7.5f, 9.5f, 12.5f, 5.5f, 12.5f, 18.5f, 7.5f, 14.5f, 3.5f, 14.5f, close = true)
            drawArc(tint, -50f, 100f, false, Offset(11.5f * s, 7f * s), Size(8f * s, 10f * s), style = Stroke(w, cap = StrokeCap.Round))
            drawArc(tint, -50f, 100f, false, Offset(11.5f * s, 4f * s), Size(14f * s, 16f * s), style = Stroke(w, cap = StrokeCap.Round))
        }
        Glyph.Restore -> {
            drawArc(tint, -70f, 300f, false, Offset(5f * s, 5f * s), Size(14f * s, 14f * s), style = Stroke(w, cap = StrokeCap.Round))
            poly(13.5f, 3.5f, 16.5f, 6.5f, 12.5f, 8f, fill = true)
        }
        Glyph.Pin -> {
            poly(9f, 3.5f, 15f, 3.5f, 14f, 9f, 18f, 13f, 18f, 15f, 6f, 15f, 6f, 13f, 10f, 9f, close = true)
            line(12f, 15f, 12f, 21f)
        }
        Glyph.Book -> {
            poly(4f, 5f, 20f, 5f, 20f, 19f, 4f, 19f, close = true)
            line(8.5f, 5f, 8.5f, 19f); line(11.5f, 9f, 17f, 9f); line(11.5f, 12.5f, 17f, 12.5f)
        }
        Glyph.More -> {
            drawCircle(tint, 2f * s, Offset(5.5f * s, 12f * s))
            drawCircle(tint, 2f * s, Offset(12f * s, 12f * s))
            drawCircle(tint, 2f * s, Offset(18.5f * s, 12f * s))
        }
        Glyph.Download -> {
            line(12f, 4f, 12f, 15f); poly(8f, 11f, 12f, 15f, 16f, 11f)
            poly(5f, 16f, 5f, 20f, 19f, 20f, 19f, 16f)
        }
        Glyph.Edit -> {
            poly(5f, 19f, 6f, 14.5f, 15.5f, 5f, 19f, 8.5f, 9.5f, 18f, close = true)
            line(13f, 7.5f, 16.5f, 11f)
        }
        Glyph.Info -> {
            circle(12f, 12f, 8.5f); line(12f, 11f, 12f, 16.5f); drawCircle(tint, 1.2f * s, Offset(12f * s, 8f * s))
        }
        Glyph.ChevronRight -> { poly(9f, 5f, 16f, 12f, 9f, 19f) }
        Glyph.ChevronLeft -> { poly(15f, 5f, 8f, 12f, 15f, 19f) }
    }
}

@Composable
fun GlassIconButton(
    glyph: Glyph,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Desk.cream,
    active: Boolean = false,
    size: Dp = 42.dp,
    label: String? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(if (active) tint.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        GlyphIcon(glyph, if (active) tint else tint.copy(alpha = 0.72f), size = size * 0.52f)
    }
}

/** A minimal slider drawn in the typewriter instrument style. */
@Composable
fun MonoSlider(
    value: Float,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    range: ClosedFloatingPointRange<Float> = 0f..1f,
    accent: Color = Desk.cream,
) {
    val fraction = ((value - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)
    var widthPx by remember { mutableStateOf(1f) }
    fun fromX(x: Float): Float =
        (range.start + (x / widthPx).coerceIn(0f, 1f) * (range.endInclusive - range.start))
    Box(
        modifier = modifier
            .height(36.dp)
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(range) {
                detectTapGestures { off -> onChange(fromX(off.x)) }
            }
            .pointerInput(range) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    onChange(fromX(change.position.x))
                }
            }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val y = size.height / 2f
            val x0 = 10.dp.toPx()
            val x1 = size.width - 10.dp.toPx()
            for (i in 0..10) {
                val x = x0 + (x1 - x0) * i / 10f
                val major = i % 5 == 0
                drawLine(
                    accent.copy(alpha = if (major) 0.42f else 0.18f),
                    Offset(x, y - 9.dp.toPx()), Offset(x, y + 9.dp.toPx()),
                    1.dp.toPx()
                )
            }
            val hx = x0 + (x1 - x0) * fraction
            drawLine(accent.copy(alpha = 0.28f), Offset(x0, y), Offset(hx, y), 1.4.dp.toPx())
            drawRoundRect(
                color = accent,
                topLeft = Offset(hx - 4.dp.toPx(), y - 11.dp.toPx()),
                size = Size(8.dp.toPx(), 22.dp.toPx()),
                cornerRadius = CornerRadius(3.dp.toPx())
            )
            drawRoundRect(
                color = Color(0xFF171513),
                topLeft = Offset(hx - 1.dp.toPx(), y - 6.dp.toPx()),
                size = Size(2.dp.toPx(), 12.dp.toPx()),
                cornerRadius = CornerRadius(1.dp.toPx())
            )
        }
    }
}

@Composable
fun PaperLabel(text: String, color: Color, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontFamily = Mono.Body,
        fontSize = 12.sp,
        letterSpacing = 2.2.sp,
        fontWeight = FontWeight.Normal
    )
}

@Composable
fun ChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    ink: Color,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (selected) ink.copy(alpha = 0.08f) else Color.Transparent)
            .border(
                width = if (selected) 1.4.dp else 1.dp,
                color = ink.copy(alpha = if (selected) 0.85f else 0.28f),
                shape = shape
            )
            .clickable { onClick() }
            .padding(horizontal = 13.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = ink.copy(alpha = if (selected) 1f else 0.72f),
            fontFamily = Mono.Body,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

/** On-paper bottom sheet, matching Platen's settings sheets. */
@Composable
fun MonoSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    title: String,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = remember { paletteFor("cream", false) }
    if (!visible) return
    val transition = remember { MutableTransitionState(false) }
    transition.targetState = true
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(visibleState = transition, enter = fadeIn(tween(220)), exit = fadeOut(tween(180))) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.62f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onDismiss() }
            )
        }
        AnimatedVisibility(
            visibleState = transition,
            enter = slideInVertically(tween(300)) { it } + fadeIn(tween(220)),
            exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(180)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            PaperSheet(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.86f)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { },
                palette = palette,
                curved = false,
                seed = 503,
                lampIntensity = 0.55f
            ) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp)
                        .padding(top = 12.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Box(
                        Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(40.dp).height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(palette.ink.copy(alpha = 0.25f))
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(title, color = palette.ink, fontFamily = Mono.Body, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.weight(1f))
                        Text(
                            "Done",
                            color = palette.ink.copy(alpha = 0.7f),
                            fontFamily = Mono.Body,
                            fontSize = 13.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onDismiss() }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                    if (subtitle != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(subtitle, color = palette.ink.copy(alpha = 0.6f), fontFamily = Mono.Body, fontSize = 12.sp, lineHeight = 18.sp)
                    }
                    Spacer(Modifier.height(14.dp))
                    content()
                    Spacer(Modifier.height(28.dp))
                }
            }
        }
    }
}

@Composable
fun SectionTitle(text: String, ink: Color, trailing: String? = null) {
    Row(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, color = ink, fontFamily = Mono.Body, fontSize = 15.sp)
        if (trailing != null) {
            Spacer(Modifier.weight(1f))
            Text(trailing, color = ink.copy(alpha = 0.55f), fontFamily = Mono.Body, fontSize = 11.sp, letterSpacing = 1.sp)
        }
    }
}

@Composable
fun Swatch(color: Color, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(36.dp)
            .clip(CircleShape)
            .border(1.dp, Color.Black.copy(alpha = 0.2f), CircleShape)
            .padding(5.dp)
            .clip(CircleShape)
            .background(color)
            .then(
                if (selected) Modifier.border(2.dp, Color(0xFF2A251F), CircleShape) else Modifier
            )
            .clickable { onClick() }
    )
}

/** A sheet preview used in the library list. */
@Composable
fun PaperCard(
    palette: PaperPalette,
    seed: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    PaperSheet(
        modifier = modifier,
        palette = palette,
        curved = false,
        seed = seed,
        lampIntensity = 0.35f
    ) {
        content()
    }
}
