package com.dlox.monograph.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dlox.monograph.data.AppSettings
import com.dlox.monograph.data.Entry
import com.dlox.monograph.ui.components.ChoiceChip
import com.dlox.monograph.ui.components.Glyph
import com.dlox.monograph.ui.components.GlyphIcon
import com.dlox.monograph.ui.components.MonoSlider
import com.dlox.monograph.ui.components.PaperLabel
import com.dlox.monograph.ui.components.SectionTitle
import com.dlox.monograph.ui.components.Swatch
import com.dlox.monograph.ui.theme.Desk
import com.dlox.monograph.ui.theme.Mono
import com.dlox.monograph.ui.theme.PaperToneLabels
import com.dlox.monograph.ui.theme.PaperTones
import com.dlox.monograph.ui.theme.paletteFor
import kotlin.math.max

private val sheetInk = Color(0xFF2A251F)

typealias SettingsUpdate = ((AppSettings) -> AppSettings) -> Unit

// ---------------------------------------------------------------- style sheet

@Composable
fun StyleSheetContent(settings: AppSettings, update: SettingsUpdate) {
    val ink = sheetInk

    SectionTitle("Paper", ink, PaperToneLabels[settings.paperTone] ?: "Original")
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PaperTones.forEach { tone ->
            Swatch(
                color = paletteFor(tone, false).base,
                selected = settings.paperTone == tone,
                onClick = { update { it.copy(paperTone = tone) } }
            )
        }
    }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ChoiceChip("Curved sheet", settings.curvedPaper, { update { it.copy(curvedPaper = true) } }, ink)
        ChoiceChip("Flat sheet", !settings.curvedPaper, { update { it.copy(curvedPaper = false) } }, ink)
    }

    LabeledSlider(
        label = "Type size",
        valueText = "${settings.typeSize.toInt()} pt",
        value = settings.typeSize,
        range = 12f..24f,
        onChange = { v -> update { it.copy(typeSize = v) } }
    )
    LabeledSlider(
        label = "Margins",
        valueText = "${settings.margin.toInt()}",
        value = settings.margin,
        range = 14f..44f,
        onChange = { v -> update { it.copy(margin = v) } }
    )
    SectionTitle("Alignment", ink)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ChoiceChip("Left", settings.alignment == "start", { update { it.copy(alignment = "start") } }, ink)
        ChoiceChip("Centred", settings.alignment == "center", { update { it.copy(alignment = "center") } }, ink)
    }

    SectionTitle("Sound & touch", ink)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ChoiceChip("Typewriter sound · on", settings.soundOn, { update { it.copy(soundOn = true) } }, ink)
        ChoiceChip("off", !settings.soundOn, { update { it.copy(soundOn = false) } }, ink)
    }
    LabeledSlider(
        label = "Volume",
        valueText = "${(settings.soundVolume * 100).toInt()}%",
        value = settings.soundVolume,
        onChange = { v -> update { it.copy(soundVolume = v) } }
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ChoiceChip("Haptics · on", settings.hapticsOn, { update { it.copy(hapticsOn = true) } }, ink)
        ChoiceChip("off", !settings.hapticsOn, { update { it.copy(hapticsOn = false) } }, ink)
    }
    LabeledSlider(
        label = "Hammer strength",
        valueText = "${(settings.hapticStrength * 100).toInt()}%",
        value = settings.hapticStrength,
        onChange = { v -> update { it.copy(hapticStrength = v) } }
    )
}

// ------------------------------------------------------------------ ink sheet

@Composable
fun InkSheetContent(settings: AppSettings, update: SettingsUpdate) {
    val ink = sheetInk
    val styles = listOf(
        "fresh" to "Fresh — light, quick strikes that barely kiss the page.",
        "seasoned" to "Seasoned — the classic ribbon, a little uneven and warm.",
        "worn" to "Worn — old type bars, soft ink and honest imperfections.",
        "clean" to "Clean — crisp, even letters with almost no feathering."
    )
    SectionTitle("Ribbon", ink, settings.inkStyle.replaceFirstChar { it.uppercase() })
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        styles.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                pair.forEach { (key, _) ->
                    ChoiceChip(
                        label = key.replaceFirstChar { it.uppercase() },
                        selected = settings.inkStyle == key,
                        onClick = { update { it.copy(inkStyle = key) } },
                        ink = ink,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    Text(
        text = styles.firstOrNull { it.first == settings.inkStyle }?.second ?: "",
        color = ink.copy(alpha = 0.68f),
        fontFamily = Mono.Body,
        fontSize = 12.sp,
        lineHeight = 19.sp
    )
    LabeledSlider(
        label = "Ink darkness",
        valueText = "${(settings.inkDensity * 100).toInt()}%",
        value = settings.inkDensity,
        range = 0.35f..1f,
        onChange = { v -> update { it.copy(inkDensity = v) } }
    )
    Spacer(Modifier.height(4.dp))
    Text(
        text = "Tip: the page itself is always ready to show ink — turn the darkness down for faded letters, or up for a fresh ribbon.",
        color = ink.copy(alpha = 0.55f),
        fontFamily = Mono.Body,
        fontSize = 12.sp,
        lineHeight = 19.sp
    )
}

// ----------------------------------------------------------------- lamp sheet

@Composable
fun LampSheetContent(
    settings: AppSettings,
    night: Boolean,
    onSetNight: (Boolean) -> Unit,
    update: SettingsUpdate,
) {
    val ink = sheetInk
    SectionTitle("Writing light", ink, if (night) "Night" else "Day")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ChoiceChip("Daylight", !night, { onSetNight(false) }, ink, Modifier.weight(1f))
        ChoiceChip("Night writing", night, { onSetNight(true) }, ink, Modifier.weight(1f))
    }
    Spacer(Modifier.height(6.dp))
    Text(
        text = "At night the sheet goes dark and the capsule becomes a desk lamp. Its light only falls forward, up the page where you are typing, and fades with distance. Long-press the capsule on the rail to switch quickly while writing.",
        color = ink.copy(alpha = 0.6f),
        fontFamily = Mono.Body,
        fontSize = 12.sp,
        lineHeight = 19.sp
    )
    LabeledSlider(
        label = "Intensity",
        valueText = "${(settings.lampIntensity * 100).toInt()}%",
        value = settings.lampIntensity,
        onChange = { v -> update { it.copy(lampIntensity = v) } }
    )
    LabeledSlider(
        label = "Spread",
        valueText = "${(settings.lampBeam * 100).toInt()}°",
        value = settings.lampBeam,
        onChange = { v -> update { it.copy(lampBeam = v) } }
    )
    LabeledSlider(
        label = "Reach",
        valueText = "${(settings.lampReach * 100).toInt()}%",
        value = settings.lampReach,
        onChange = { v -> update { it.copy(lampReach = v) } }
    )
    LabeledSlider(
        label = "Warmth",
        valueText = "${(settings.lampWarmth * 100).toInt()}%",
        value = settings.lampWarmth,
        onChange = { v -> update { it.copy(lampWarmth = v) } }
    )
}

// ----------------------------------------------------------------- more sheet

@Composable
fun MoreSheetContent(
    entry: Entry,
    onExport: () -> Unit,
    onPin: () -> Unit,
    onDuplicate: () -> Unit,
    onTrash: () -> Unit,
) {
    val ink = sheetInk
    val words = entry.wordCount
    val chars = entry.charCount
    val minutes = max(1, words / 200)

    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, ink.copy(alpha = 0.18f), RoundedCornerShape(12.dp))
            .padding(vertical = 14.dp, horizontal = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        StatCell("${formatNumber(words)}", "words")
        StatCell("${formatNumber(chars)}", "characters")
        StatCell("$minutes min", "to read")
    }
    Spacer(Modifier.height(14.dp))

    SheetAction(Glyph.Pin, if (entry.pinned) "Unpin from the top" else "Pin to the top", ink, onPin)
    SheetAction(Glyph.Share, "Export or share this page", ink, onExport)
    SheetAction(Glyph.Paper, "Duplicate this page", ink, onDuplicate)
    Spacer(Modifier.height(10.dp))
    SheetAction(Glyph.Trash, "Move to Recently Deleted", Desk.danger, onTrash)

    Spacer(Modifier.height(18.dp))
    Text(
        text = "Stored privately on this device. No limits on pages or length — write as much as you like.",
        color = ink.copy(alpha = 0.5f),
        fontFamily = Mono.Body,
        fontSize = 11.sp,
        lineHeight = 17.sp
    )
}

private fun formatNumber(n: Int): String = formatCount(n)

@Composable
private fun StatCell(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = sheetInk, fontFamily = Mono.Body, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(3.dp))
        PaperLabel(label.uppercase(), sheetInk.copy(alpha = 0.5f))
    }
}

@Composable
private fun SheetAction(glyph: Glyph, label: String, tint: Color, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(vertical = 13.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GlyphIcon(glyph, tint, size = 20.dp)
        Spacer(Modifier.width(14.dp))
        Text(label, color = tint, fontFamily = Mono.Body, fontSize = 14.sp, modifier = Modifier.weight(1f))
        GlyphIcon(Glyph.ChevronRight, tint.copy(alpha = 0.45f), size = 16.dp)
    }
}

// -------------------------------------------------------------------- helpers

@Composable
fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    onChange: (Float) -> Unit,
    range: ClosedFloatingPointRange<Float> = 0f..1f,
) {
    val ink = sheetInk
    Column(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            PaperLabel(label.uppercase(), ink.copy(alpha = 0.62f))
            Spacer(Modifier.weight(1f))
            Text(valueText, color = ink.copy(alpha = 0.82f), fontFamily = Mono.Body, fontSize = 11.sp)
        }
        MonoSlider(
            value = value,
            onChange = onChange,
            modifier = Modifier.fillMaxWidth(),
            range = range,
            accent = ink
        )
    }
}

@Composable
fun TogglePill(label: String, on: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val ink = sheetInk
    Row(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (on) ink.copy(alpha = 0.06f) else Color.Transparent)
            .border(1.dp, ink.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
            .clickable { onChange(!on) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = ink, fontFamily = Mono.Body, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Box(
            Modifier
                .size(38.dp, 22.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(if (on) Color(0xFF6E8E5E) else ink.copy(alpha = 0.22f))
        ) {
            Box(
                Modifier
                    .align(if (on) Alignment.CenterEnd else Alignment.CenterStart)
                    .padding(horizontal = 3.dp)
                    .size(16.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFF6F1E6))
            )
        }
    }
}
