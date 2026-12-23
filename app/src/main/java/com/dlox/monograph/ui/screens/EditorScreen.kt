package com.dlox.monograph.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dlox.monograph.audio.SoundEngine
import com.dlox.monograph.data.AppSettings
import com.dlox.monograph.data.Entry
import com.dlox.monograph.data.MonographStore
import com.dlox.monograph.haptics.HapticEngine
import com.dlox.monograph.ui.components.DeskBackdrop
import com.dlox.monograph.ui.components.GlassIconButton
import com.dlox.monograph.ui.components.Glyph
import com.dlox.monograph.ui.components.GlyphIcon
import com.dlox.monograph.ui.components.MonoSheet
import com.dlox.monograph.ui.components.PaperSheet
import com.dlox.monograph.ui.components.drawCapsule
import com.dlox.monograph.ui.components.drawHammer
import com.dlox.monograph.ui.components.drawRail
import com.dlox.monograph.ui.theme.Desk
import com.dlox.monograph.ui.theme.Mono
import com.dlox.monograph.ui.theme.inkProfile
import com.dlox.monograph.ui.theme.paletteFor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.tan

private enum class EditorSheet { None, Style, Ink, Lamp, More }

@Composable
fun EditorScreen(
    entry: Entry,
    settings: AppSettings,
    store: MonographStore,
    sound: SoundEngine,
    haptics: HapticEngine,
    onBack: () -> Unit,
    onExport: (Entry) -> Unit,
    onDuplicate: (Entry) -> Unit,
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val palette = paletteFor(settings.paperTone, entry.night)
    val inkProf = inkProfile(settings.inkStyle, settings.inkDensity)
    val ink = palette.ink.copy(alpha = inkProf.alpha)
    val night = entry.night

    var tfv by remember(entry.id) {
        mutableStateOf(TextFieldValue(entry.text, TextRange(entry.text.length)))
    }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    var isFocused by remember { mutableStateOf(false) }
    var viewportPx by remember { mutableFloatStateOf(0f) }
    var containerWidthPx by remember { mutableFloatStateOf(0f) }
    var sheet by remember { mutableStateOf(EditorSheet.None) }
    val scrollState = rememberScrollState()
    // 0 at the top of a page, 1 once the sheet has scrolled a line's worth upward.
    val scrollTilt = (scrollState.value / with(density) { 190.dp.toPx() }).coerceIn(0f, 1f)
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    var sheetWasOpen by remember { mutableStateOf(false) }
    fun openSheet(target: EditorSheet) {
        runCatching { focusManager.clearFocus() }
        sheetWasOpen = true
        sheet = target
    }

    LaunchedEffect(sheet) {
        if (sheet == EditorSheet.None && sheetWasOpen) {
            sheetWasOpen = false
            delay(170)
            runCatching { focusRequester.requestFocus() }
        }
    }

    val textTopPad = 40.dp
    val bottomPad = 190.dp
    val railGap = 20.dp
    val paperTop = 8.dp
    val capsuleHalf = 39.dp
    val capsuleEdge = 14.dp
    val toolbarReserve = 92.dp

    val textTopPx = with(density) { textTopPad.toPx() }
    val marginPx = with(density) { settings.margin.dp.toPx() }
    val railGapPx = with(density) { railGap.toPx() }
    val paperTopPx = with(density) { paperTop.toPx() }
    val capsuleHalfPx = with(density) { capsuleHalf.toPx() }
    val capsuleEdgePx = with(density) { capsuleEdge.toPx() }
    val toolbarReservePx = with(density) { toolbarReserve.toPx() }
    val cursorNudgePx = with(density) { 7.dp.toPx() }

    val typeSize = settings.typeSize.sp
    val lineHeight = (settings.typeSize * 1.6f).sp
    val centered = settings.alignment == "center"

    LaunchedEffect(entry.id) {
        delay(220)
        runCatching { focusRequester.requestFocus() }
    }

    fun commonPrefix(a: String, b: String): Int {
        val n = min(a.length, b.length)
        var i = 0
        while (i < n && a[i] == b[i]) i++
        return i
    }

    fun commonSuffix(a: String, b: String, prefix: Int): Int {
        var i = 0
        val n = min(a.length, b.length) - prefix
        while (i < n && a[a.length - 1 - i] == b[b.length - 1 - i]) i++
        return i
    }

    fun onValueChange(next: TextFieldValue) {
        val oldText = tfv.text
        val newText = next.text
        if (oldText != newText) {
            val prefix = commonPrefix(oldText, newText)
            val suffix = commonSuffix(oldText, newText, prefix)
            val insertedLen = newText.length - prefix - suffix
            if (insertedLen > 0) {
                val inserted = newText.substring(prefix, prefix + insertedLen)
                val last = inserted.last()
                when {
                    inserted.contains('\n') -> {
                        if (settings.soundOn) sound.playReturn(settings.soundVolume)
                        if (settings.hapticsOn) haptics.enter(settings.hapticStrength)
                    }
                    last == ' ' -> {
                        if (settings.soundOn) sound.playSpace(settings.soundVolume)
                        if (settings.hapticsOn) haptics.space(settings.hapticStrength)
                    }
                    else -> {
                        if (settings.soundOn) sound.playKey(settings.soundVolume)
                        if (settings.hapticsOn) haptics.key(settings.hapticStrength)
                    }
                }
            } else if (newText.length < oldText.length) {
                if (settings.soundOn) sound.playBackspace(settings.soundVolume)
                if (settings.hapticsOn) haptics.backspace(settings.hapticStrength)
            }
            store.updateText(entry.id, newText)
        }
        tfv = next
    }

    val cursorOffset = tfv.selection.end.coerceIn(0, tfv.text.length)
    val cursorRect = remember(layout, cursorOffset, tfv.text.length) {
        layout?.let { runCatching { it.getCursorRect(cursorOffset) }.getOrNull() }
    }
    val cursorBottomContent = if (cursorRect != null) textTopPx + cursorRect.bottom else -1f
    val targetCapsuleX = if (cursorRect != null && containerWidthPx > 0f) {
        (marginPx + cursorRect.left + cursorNudgePx)
            .coerceIn(capsuleHalfPx + capsuleEdgePx, containerWidthPx - capsuleHalfPx - capsuleEdgePx)
    } else null

    // Animatable keeps its last position when a layout frame is briefly missing,
    // so fast typing never makes the rail flicker back to the top.
    val cursorBottomAnim = remember(entry.id) { Animatable(textTopPx) }
    var cursorAnimInit by remember(entry.id) { mutableStateOf(false) }
    LaunchedEffect(cursorBottomContent, entry.id) {
        if (cursorBottomContent >= 0f) {
            if (!cursorAnimInit) {
                cursorBottomAnim.snapTo(cursorBottomContent)
                cursorAnimInit = true
            } else {
                cursorBottomAnim.animateTo(
                    cursorBottomContent,
                    spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
                )
            }
        }
    }
    val animatedCursorBottom = cursorBottomAnim.value

    val capsuleXAnim = remember(entry.id) { Animatable(0f) }
    var capsuleAnimInit by remember(entry.id) { mutableStateOf(false) }
    LaunchedEffect(targetCapsuleX, entry.id) {
        val target = targetCapsuleX ?: return@LaunchedEffect
        if (!capsuleAnimInit) {
            capsuleXAnim.snapTo(target)
            capsuleAnimInit = true
        } else {
            capsuleXAnim.animateTo(
                target,
                spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow)
            )
        }
    }
    val animatedCapsuleX = capsuleXAnim.value

    val railLocalY = animatedCursorBottom + railGapPx - scrollState.value
    val railScreenY = paperTopPx + railLocalY
    val capsuleLocalY = animatedCursorBottom + railGapPx + (with(density) { 0.5.dp.toPx() }) - scrollState.value

    // Keep the line the writer is on above the rail, lamp and toolbar.
    LaunchedEffect(cursorBottomContent, viewportPx, scrollState.maxValue, viewportPx > 0f) {
        if (cursorRect == null || viewportPx <= 0f) return@LaunchedEffect
        val bottom = cursorBottomContent + railGapPx + toolbarReservePx
        val top = textTopPx + cursorRect.top
        val view = scrollState.value
        if (bottom > view + viewportPx) {
            val target = (bottom - viewportPx).toInt().coerceAtMost(scrollState.maxValue)
            if (target > view) scrollState.animateScrollTo(target)
        } else if (top < view + with(density) { 18.dp.toPx() }) {
            scrollState.animateScrollTo(max(0, (top - with(density) { 36.dp.toPx() }).toInt()))
        }
    }

    fun toggleNight() {
        store.toggleNight(entry.id)
        if (settings.hapticsOn) haptics.ui(settings.hapticStrength)
    }

    Box(Modifier.fillMaxSize()) {
        DeskBackdrop(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
        ) {
            // ---------------------------------------------------------- top bar
            Row(
                Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassIconButton(Glyph.Back, onClick = onBack, tint = Desk.cream, size = 44.dp)
                Spacer(Modifier.weight(1f))
                Text(
                    text = if (settings.showCharCount) "${formatCount(tfv.text.length)} / ∞" else "",
                    color = Desk.dim.copy(alpha = 0.85f),
                    fontFamily = Mono.Body,
                    fontSize = 12.sp,
                    letterSpacing = 1.4.sp,
                    modifier = Modifier.padding(end = 12.dp)
                )
            }

            // ------------------------------------------------------------ paper
            Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .onSizeChanged { containerWidthPx = it.width.toFloat() }
                    // As the page scrolls up, the whole sheet tilts back into the machine:
                    // its top edge recedes, narrows and softens with real perspective. Keeping the
                    // transform on this container means text, rail, capsule and caret move as one.
                    .graphicsLayer {
                        rotationX = -15f * scrollTilt
                        transformOrigin = TransformOrigin(0.5f, 1f)
                        cameraDistance = viewportPx.coerceAtLeast(1f) * 2.2f
                    }
            ) {
                PaperSheet(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = paperTop)
                        .onSizeChanged { viewportPx = it.height.toFloat() },
                    palette = palette,
                    curved = settings.curvedPaper,
                    seed = entry.id.hashCode() and 0x7fffffff,
                    lampIntensity = if (night) 0f else settings.lampIntensity
                ) {
                    // tapping bare paper brings the keyboard back
                    Box(
                        Modifier
                            .matchParentSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { runCatching { focusRequester.requestFocus() } }
                    )
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .padding(top = textTopPad, bottom = bottomPad)
                    ) {
                        Box(Modifier.fillMaxWidth().padding(horizontal = settings.margin.dp)) {
                            BasicTextField(
                                value = tfv,
                                onValueChange = ::onValueChange,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester)
                                    .onFocusChanged { isFocused = it.isFocused },
                                onTextLayout = { layout = it },
                                textStyle = TextStyle(
                                    color = ink,
                                    fontFamily = Mono.Body,
                                    fontSize = typeSize,
                                    lineHeight = lineHeight,
                                    letterSpacing = 0.4.sp,
                                    textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                                    shadow = Shadow(
                                        color = palette.ink.copy(alpha = (inkProf.alpha * 0.45f).coerceAtMost(0.8f)),
                                        offset = Offset(0.5f, 0.6f),
                                        blurRadius = 0.6f + inkProf.bleed * 2.2f
                                    )
                                ),
                                cursorBrush = SolidColor(Color.Transparent),
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Sentences,
                                    autoCorrect = true,
                                    keyboardType = KeyboardType.Text,
                                    imeAction = ImeAction.Default
                                )
                            )
                            if (tfv.text.isEmpty()) {
                                Text(
                                    text = "Begin a new page…",
                                    color = palette.ink.copy(alpha = 0.28f),
                                    fontFamily = Mono.Body,
                                    fontSize = typeSize,
                                    lineHeight = lineHeight,
                                    letterSpacing = 0.4.sp,
                                    textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        Spacer(Modifier.height(40.dp))
                    }

                    // night lamp beam spilling upward from the capsule
                    if (night && cursorRect != null) {
                        val beamX = animatedCapsuleX
                        val capsuleTopLocal = capsuleLocalY - with(density) { 17.5.dp.toPx() }
                        if (beamX > 0f && capsuleTopLocal > 0f) {
                            NightBeam(
                                modifier = Modifier.fillMaxSize(),
                                apexX = beamX,
                                apexY = capsuleTopLocal,
                                intensity = settings.lampIntensity,
                                beam = settings.lampBeam,
                                reach = settings.lampReach,
                                warmth = settings.lampWarmth
                            )
                        }
                    }

                    // the mouth of the machine: paper darkens as it rolls up and away
                    if (scrollTilt > 0.001f) {
                        val foldShade = if (palette.dark) Color.Black else palette.edge
                        Box(
                            Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .height(150.dp)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            foldShade.copy(alpha = 0.44f * scrollTilt),
                                            foldShade.copy(alpha = 0.18f * scrollTilt),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                    }
                }

                // rail, hammer, capsule and blinking caret drawn above the sheet
                if (cursorRect != null && containerWidthPx > 0f) {
                    Canvas(Modifier.fillMaxSize()) {
                        val railY = railScreenY
                        if (railY > -40f && railY < size.height + 40f) {
                            val caretX = marginPx + cursorRect.left
                            val caretTop = paperTopPx + textTopPx + cursorRect.top - scrollState.value
                            val caretH = cursorRect.height
                            if (caretTop > -caretH && caretTop < size.height) {
                                drawRoundRect(
                                    color = ink.copy(alpha = if (isFocused) 0.55f else 0.25f),
                                    topLeft = Offset(caretX, caretTop + caretH * 0.12f),
                                    size = androidx.compose.ui.geometry.Size(2.dp.toPx(), caretH * 0.76f),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.dp.toPx())
                                )
                            }
                            drawRail(railY, size.width, settings.railFinish)
                            drawCapsule(
                                centerX = animatedCapsuleX,
                                centerY = railY + 0.5.dp.toPx(),
                                color = Color(settings.capsuleColor),
                                style = settings.capsuleStyle,
                                night = night
                            )
                            drawHammer(
                                centerX = animatedCapsuleX,
                                capsuleTopY = railY + 0.5.dp.toPx() - 17.5.dp.toPx()
                            )
                        }
                    }

                    // invisible hit area on the capsule: long-press toggles the lamp
                    Box(
                        Modifier
                            .offset {
                                IntOffset(
                                    (animatedCapsuleX - with(density) { 42.dp.toPx() }).toInt(),
                                    (railScreenY - with(density) { 24.dp.toPx() }).toInt()
                                )
                            }
                            .size(84.dp, 48.dp)
                            .pointerInput(entry.id) {
                                detectTapGestures(
                                    onTap = { runCatching { focusRequester.requestFocus() } },
                                    onLongPress = { toggleNight() }
                                )
                            }
                    )
                }

                // bottom-right lamp button sitting on the paper
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 18.dp, bottom = 82.dp)
                ) {
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(if (night) Color(0xFFFFC98A).copy(alpha = 0.18f) else Color.Transparent)
                            .clickable { openSheet(EditorSheet.Lamp) },
                        contentAlignment = Alignment.Center
                    ) {
                        GlyphIcon(
                            if (night) Glyph.Moon else Glyph.Sun,
                            palette.ink.copy(alpha = if (night) 0.95f else 0.72f),
                            size = 21.dp
                        )
                    }
                }
            }
        }

        // ----------------------------------------------------------- quick bar
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .imePadding()
                .navigationBarsPadding()
                .padding(bottom = 8.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(Desk.glass)
                .border(1.dp, Desk.glassEdge, RoundedCornerShape(28.dp))
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassIconButton(Glyph.Paper, onClick = { openSheet(EditorSheet.Style) }, tint = Desk.cream, active = sheet == EditorSheet.Style)
            GlassIconButton(Glyph.Ink, onClick = { openSheet(EditorSheet.Ink) }, tint = Desk.cream, active = sheet == EditorSheet.Ink)
            GlassIconButton(if (night) Glyph.Moon else Glyph.Sun, onClick = { openSheet(EditorSheet.Lamp) }, tint = if (night) Desk.lamp else Desk.cream, active = sheet == EditorSheet.Lamp || night)
            GlassIconButton(Glyph.Share, onClick = { onExport(entry) }, tint = Desk.cream)
            GlassIconButton(Glyph.More, onClick = { openSheet(EditorSheet.More) }, tint = Desk.cream, active = sheet == EditorSheet.More)
        }
    }

    // ---------------------------------------------------------------- sheets
    val update: ((AppSettings) -> AppSettings) -> Unit = { transform -> store.updateSettings(transform) }

    MonoSheet(
        visible = sheet == EditorSheet.Style,
        onDismiss = { sheet = EditorSheet.None },
        title = "Paper & type",
        subtitle = "The sheet, the ink and the keys."
    ) {
        StyleSheetContent(settings, update)
    }
    MonoSheet(
        visible = sheet == EditorSheet.Ink,
        onDismiss = { sheet = EditorSheet.None },
        title = "Ink",
        subtitle = "How heavily the ribbon strikes the paper."
    ) {
        InkSheetContent(settings, update)
    }
    MonoSheet(
        visible = sheet == EditorSheet.Lamp,
        onDismiss = { sheet = EditorSheet.None },
        title = "The lamp",
        subtitle = "Long-press the capsule on the rail to switch between day and night."
    ) {
        LampSheetContent(
            settings = settings,
            night = night,
            onSetNight = { want -> if (want != entry.night) toggleNight() },
            update = update
        )
    }
    MonoSheet(
        visible = sheet == EditorSheet.More,
        onDismiss = { sheet = EditorSheet.None },
        title = "This page",
        subtitle = "Last edited ${com.dlox.monograph.data.Dates.stamp(entry.updatedAt)}"
    ) {
        MoreSheetContent(
            entry = entry,
            onExport = { sheet = EditorSheet.None; onExport(entry) },
            onPin = { store.togglePin(entry.id); if (settings.hapticsOn) haptics.ui(settings.hapticStrength) },
            onDuplicate = { sheet = EditorSheet.None; onDuplicate(entry) },
            onTrash = { sheet = EditorSheet.None; store.moveToTrash(entry.id); onBack() }
        )
    }
    }
}

@Composable
private fun NightBeam(
    modifier: Modifier,
    apexX: Float,
    apexY: Float,
    intensity: Float,
    beam: Float,
    reach: Float,
    warmth: Float,
) {
    Canvas(modifier) {
        if (apexX <= 0f || apexY <= 0f) return@Canvas
        val inten = intensity.coerceIn(0f, 1f)
        if (inten <= 0.001f) return@Canvas
        val warm = lerpWarm(warmth)

        // The lamp sits in the capsule and throws a forward cone up the page. Reach sets how far
        // that cone carries; it always dies to zero before the top edge, like a real bulb.
        val distToTop = apexY.coerceAtLeast(1f)
        val length = (distToTop * (0.34f + 0.66f * reach.coerceIn(0f, 1f))).coerceAtMost(distToTop)
        val halfAngle = Math.toRadians((8f + 32f * beam.coerceIn(0f, 1f)).toDouble())
        val spread = (tan(halfAngle) * length).toFloat()

        clipRect(left = 0f, top = 0f, right = size.width, bottom = apexY) {
            // A small near-field bloom that stays strictly on the upper side of the capsule.
            val haloR = (58.dp.toPx() * (0.65f + 0.55f * inten)).coerceAtMost(distToTop * 0.85f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        warm.copy(alpha = 0.20f * inten),
                        warm.copy(alpha = 0.06f * inten),
                        Color.Transparent
                    ),
                    center = Offset(apexX, apexY),
                    radius = haloR
                ),
                radius = haloR,
                center = Offset(apexX, apexY)
            )

            // The cone is built from many nested, very faint triangles. Their edges fade into
            // each other, giving a soft beam instead of a hard geometric wedge.
            val layers = 12
            for (i in 0 until layers) {
                val k = i.toFloat() / (layers - 1)        // 0 = widest shell, 1 = narrowest core
                val halfWidth = spread * (1.28f - 0.78f * k)
                val path = Path().apply {
                    moveTo(apexX, apexY)
                    lineTo(apexX - halfWidth, apexY - length)
                    lineTo(apexX + halfWidth, apexY - length)
                    close()
                }
                val a = (0.042f + 0.105f * k * k) * inten
                drawPath(
                    path = path,
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.00f to warm.copy(alpha = a),
                            0.12f to warm.copy(alpha = a * 0.74f),
                            0.30f to warm.copy(alpha = a * 0.44f),
                            0.55f to warm.copy(alpha = a * 0.20f),
                            0.78f to warm.copy(alpha = a * 0.06f),
                            1.00f to Color.Transparent
                        ),
                        center = Offset(apexX, apexY),
                        radius = length
                    )
                )
            }

            // Hot filament core right at the lens.
            val coreR = 64.dp.toPx().coerceAtMost(length * 0.7f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFF0D2).copy(alpha = 0.34f * inten),
                        warm.copy(alpha = 0.14f * inten),
                        Color.Transparent
                    ),
                    center = Offset(apexX, apexY),
                    radius = coreR
                ),
                radius = coreR,
                center = Offset(apexX, apexY)
            )
        }
    }
}

private fun lerpWarm(warmth: Float): Color {
    val cool = Color(0xFFFFF2D8)
    val warm = Color(0xFFFFA24A)
    val t = warmth.coerceIn(0f, 1f)
    return Color(
        red = cool.red + (warm.red - cool.red) * t,
        green = cool.green + (warm.green - cool.green) * t,
        blue = cool.blue + (warm.blue - cool.blue) * t
    )
}

fun formatCount(n: Int): String {
    val s = n.toString()
    val sb = StringBuilder()
    for ((i, c) in s.withIndex()) {
        if (i > 0 && (s.length - i) % 3 == 0) sb.append(' ')
        sb.append(c)
    }
    return sb.toString()
}

@Suppress("unused")
private fun editorSubtitle(entry: Entry, words: Int, mins: Int): String {
    return String.format(Locale.US, "%d words · %d min read", words, max(1, mins))
}
