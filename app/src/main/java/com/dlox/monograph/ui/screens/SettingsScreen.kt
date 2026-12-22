package com.dlox.monograph.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dlox.monograph.data.AppSettings
import com.dlox.monograph.data.MonographStore
import com.dlox.monograph.ui.components.ChoiceChip
import com.dlox.monograph.ui.components.DeskBackdrop
import com.dlox.monograph.ui.components.Glyph
import com.dlox.monograph.ui.components.GlyphIcon
import com.dlox.monograph.ui.components.PaperSheet
import com.dlox.monograph.ui.components.PaperTexture
import com.dlox.monograph.ui.components.SectionTitle
import com.dlox.monograph.ui.components.drawCapsule
import com.dlox.monograph.ui.components.drawHammer
import com.dlox.monograph.ui.components.drawRail
import com.dlox.monograph.ui.theme.Desk
import com.dlox.monograph.ui.theme.Mono
import com.dlox.monograph.ui.theme.paletteFor

private val capsuleColors = listOf(
    0xFFF0EAD9, 0xFFE0662E, 0xFFA9563A, 0xFF8F9A7B, 0xFF2E64B4, 0xFF3B3B3B,
    0xFFC99A2E, 0xFF6E2B34, 0xFF4E3A55, 0xFF2F5C66, 0xFFC4868C, 0xFFB4C24A
)

@Composable
fun SettingsScreen(
    settings: AppSettings,
    trashCount: Int,
    entriesCount: Int,
    store: MonographStore,
    onBack: () -> Unit,
    onOpenTrash: () -> Unit,
    onExportArchive: () -> Unit,
) {
    val palette = remember { paletteFor("cream", false) }
    val ink = palette.ink
    val update: ((AppSettings) -> AppSettings) -> Unit = { store.updateSettings(it) }

    DeskBackdrop(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = 6.dp)
        ) {
            PaperSheet(
                modifier = Modifier.fillMaxSize(),
                palette = palette,
                curved = true,
                seed = 731,
                lampIntensity = 0.7f
            ) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp)
                        .padding(top = 30.dp, bottom = 40.dp)
                ) {
                    // header
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Settings", color = ink, fontFamily = Mono.Body, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text("Capsule, rail, paper & the box.", color = ink.copy(alpha = 0.6f), fontFamily = Mono.Body, fontSize = 12.sp)
                        }
                        Text(
                            "Done",
                            color = ink.copy(alpha = 0.8f),
                            fontFamily = Mono.Body,
                            fontSize = 14.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onBack() }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }

                    // ------------------------------------------------- capsule
                    SectionTitle("Your capsule. Your finish.", ink)
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.baseShade.copy(alpha = 0.45f))
                            .border(1.dp, ink.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                    ) {
                        PaperTexture(Modifier.matchParentSize(), palette, seed = 88, lampIntensity = 0.2f, curved = false)
                        Canvas(Modifier.fillMaxWidth().height(112.dp)) {
                            val y = size.height * 0.58f
                            drawRail(y, size.width, settings.railFinish, inset = 16.dp.toPx())
                            drawCapsule(
                                centerX = size.width * 0.5f,
                                centerY = y + 0.5.dp.toPx(),
                                color = Color(settings.capsuleColor),
                                style = settings.capsuleStyle
                            )
                            drawHammer(size.width * 0.5f, y - 17.dp.toPx())
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text("A little character.", color = ink.copy(alpha = 0.6f), fontFamily = Mono.Body, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())

                    SectionTitle("Shape", ink)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("classic" to "Classic", "voxel" to "Voxel", "rock" to "Volcanic rock", "glass" to "Sea glass")
                            .chunked(2)
                            .forEach { pair ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    pair.forEach { (key, label) ->
                                        CapsuleStyleCard(
                                            label = label,
                                            selected = settings.capsuleStyle == key,
                                            ink = ink,
                                            modifier = Modifier.weight(1f),
                                            onClick = { update { it.copy(capsuleStyle = key) } }
                                        ) {
                                            Canvas(Modifier.fillMaxWidth().height(42.dp)) {
                                                drawCapsule(
                                                    centerX = size.width / 2f,
                                                    centerY = size.height / 2f,
                                                    color = Color(settings.capsuleColor),
                                                    style = key,
                                                    scale = 0.86f
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                    }

                    SectionTitle("Capsule colour", ink, "Original")
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        capsuleColors.chunked(6).forEach { row ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                row.forEach { c ->
                                    val selected = settings.capsuleColor == c
                                    Box(
                                        Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .border(1.dp, Color.Black.copy(alpha = 0.18f), CircleShape)
                                            .padding(5.dp)
                                            .clip(CircleShape)
                                            .background(Color(c))
                                            .then(if (selected) Modifier.border(2.dp, ink, CircleShape) else Modifier)
                                            .clickable { update { it.copy(capsuleColor = c) } }
                                    )
                                }
                            }
                        }
                    }

                    // ---------------------------------------------------- rail
                    SectionTitle("Rail", ink, settings.railFinish.replaceFirstChar { it.uppercase() })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("graphite" to "Graphite", "brass" to "Brass", "silver" to "Silver").forEach { (key, label) ->
                            ChoiceChip(
                                label = label,
                                selected = settings.railFinish == key,
                                onClick = { update { it.copy(railFinish = key) } },
                                ink = ink,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // --------------------------------------------- sound & touch
                    SectionTitle("Sound & touch", ink)
                    TogglePill("Typewriter sound", settings.soundOn, { on -> update { it.copy(soundOn = on) } }, Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    TogglePill("Keystroke haptics", settings.hapticsOn, { on -> update { it.copy(hapticsOn = on) } }, Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    TogglePill("Show character count", settings.showCharCount, { on -> update { it.copy(showCharCount = on) } }, Modifier.fillMaxWidth())

                    // ---------------------------------------------------- box
                    SectionTitle("The box", ink, "$entriesCount sheets")
                    SettingsRow(
                        glyph = Glyph.Restore,
                        title = "Recently Deleted",
                        trailing = if (trashCount > 0) "$trashCount" else "Empty",
                        ink = ink,
                        onClick = onOpenTrash
                    )
                    SettingsRow(
                        glyph = Glyph.Download,
                        title = "Export the whole box as PDF",
                        trailing = "",
                        ink = ink,
                        onClick = onExportArchive
                    )

                    Spacer(Modifier.height(22.dp))
                    Text(
                        text = "Monograph 2.0 · Paper & Ink\nA love letter to the typewriter, rebuilt for Android. Every page, word and setting lives on this device — there are no limits, no accounts and no subscriptions.",
                        color = ink.copy(alpha = 0.52f),
                        fontFamily = Mono.Body,
                        fontSize = 11.sp,
                        lineHeight = 18.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Inspired by the quiet joy of Platen for iOS. Not affiliated with Rafikki Studio.",
                        color = ink.copy(alpha = 0.4f),
                        fontFamily = Mono.Body,
                        fontSize = 10.sp,
                        lineHeight = 16.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(20.dp))
                }
            }
        }
    }
}

@Composable
private fun CapsuleStyleCard(
    label: String,
    selected: Boolean,
    ink: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    preview: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier
            .clip(shape)
            .background(if (selected) ink.copy(alpha = 0.05f) else Color.Transparent)
            .border(if (selected) 1.5.dp else 1.dp, ink.copy(alpha = if (selected) 0.8f else 0.18f), shape)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        preview()
        Spacer(Modifier.height(4.dp))
        Text(
            label,
            color = ink.copy(alpha = if (selected) 0.95f else 0.62f),
            fontFamily = Mono.Body,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun SettingsRow(
    glyph: Glyph,
    title: String,
    trailing: String,
    ink: Color,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(vertical = 13.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GlyphIcon(glyph, ink.copy(alpha = 0.8f), size = 19.dp)
        Spacer(Modifier.width(14.dp))
        Text(title, color = ink, fontFamily = Mono.Body, fontSize = 13.sp, modifier = Modifier.weight(1f))
        if (trailing.isNotEmpty()) {
            Text(trailing, color = ink.copy(alpha = 0.5f), fontFamily = Mono.Body, fontSize = 11.sp)
            Spacer(Modifier.width(8.dp))
        }
        GlyphIcon(Glyph.ChevronRight, ink.copy(alpha = 0.4f), size = 15.dp)
    }
}
