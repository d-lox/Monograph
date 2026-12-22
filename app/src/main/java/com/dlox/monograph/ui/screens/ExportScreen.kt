package com.dlox.monograph.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dlox.monograph.data.AppSettings
import com.dlox.monograph.data.Entry
import com.dlox.monograph.export.Exporter
import com.dlox.monograph.export.PageSize
import com.dlox.monograph.ui.components.ChoiceChip
import com.dlox.monograph.ui.components.DeskBackdrop
import com.dlox.monograph.ui.components.GlassIconButton
import com.dlox.monograph.ui.components.Glyph
import com.dlox.monograph.ui.components.GlyphIcon
import com.dlox.monograph.ui.components.PaperLabel
import com.dlox.monograph.ui.components.PaperSheet
import com.dlox.monograph.ui.theme.Desk
import com.dlox.monograph.ui.theme.Mono
import com.dlox.monograph.ui.theme.paletteFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ExportScreen(
    entry: Entry?,
    entries: List<Entry>,
    settings: AppSettings,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isArchive = entry == null

    var pageSize by remember { mutableStateOf(PageSize.A4) }
    var night by remember { mutableStateOf(entry?.night ?: settings.nightMode) }
    var preview by remember { mutableStateOf<Bitmap?>(null) }
    var rendering by remember { mutableStateOf(!isArchive) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(entry?.id, pageSize, night, settings.paperTone, settings.inkDensity, settings.inkStyle, settings.typeSize, settings.margin, settings.alignment) {
        if (entry == null) {
            preview = null
            rendering = false
            return@LaunchedEffect
        }
        rendering = true
        val rendered = withContext(Dispatchers.IO) {
            runCatching {
                Exporter.renderFirstPage(context, entry, settings, pageSize, night)
            }.getOrNull()
        }
        val previous = preview
        preview = rendered
        if (previous != null && previous !== rendered) {
            runCatching { previous.recycle() }
        }
        rendering = false
    }

    fun launchShare(block: suspend () -> File_Or_Files) {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            val result = runCatching { withContext(Dispatchers.IO) { block() } }
            busy = false
            result.onSuccess { out ->
                when (out) {
                    is File_Or_Files.Pdf -> Exporter.sharePdf(context, out.file)
                    is File_Or_Files.Images -> Exporter.shareImages(context, out.files)
                    is File_Or_Files.Plain -> Exporter.shareText(context, out.text, out.title)
                }
            }.onFailure { error = it.message ?: "Could not prepare the pages." }
        }
    }

    DeskBackdrop(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // header
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassIconButton(Glyph.Back, onClick = onBack, tint = Desk.cream, size = 44.dp)
                Spacer(Modifier.padding(start = 6.dp))
                Column(Modifier.weight(1f)) {
                    Text("Share & export", color = Desk.cream, fontFamily = Mono.Body, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text(
                        if (entry != null) entry.title else "The box · ${entries.size} ${if (entries.size == 1) "sheet" else "sheets"}",
                        color = Desk.faint,
                        fontFamily = Mono.Body,
                        fontSize = 12.sp,
                        maxLines = 1
                    )
                }
            }

            Column(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
            ) {
                // preview
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(350.dp)
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isArchive) {
                        ArchivePreview(entries, pageSize)
                    } else {
                        val bmp = preview
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Paper preview",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .aspectRatio(bmp.width.toFloat() / bmp.height.toFloat(), matchHeightConstraintsFirst = true)
                                    .shadow(14.dp, RoundedCornerShape(4.dp))
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        } else {
                            Text(
                                if (rendering) "Feeding the paper…" else "Preview unavailable",
                                color = Desk.dim,
                                fontFamily = Mono.Body,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                PaperLabel("SHEET SIZE", Desk.faint)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PageSize.entries.forEach { size ->
                        ChoiceChip(
                            label = size.label,
                            selected = pageSize == size,
                            onClick = { pageSize = size },
                            ink = Desk.cream,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                PaperLabel("PAPER", Desk.faint)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChoiceChip("Daylight sheet", !night, { night = false }, Desk.cream, Modifier.weight(1f))
                    ChoiceChip("Night sheet", night, { night = true }, Desk.cream, Modifier.weight(1f))
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    text = if (isArchive)
                        "Every sheet in the box, in order, with a cover page. Print-ready pages at 150 dpi with textured paper and real typewriter ink."
                    else
                        "Print-ready pages at 150 dpi with textured paper, real typewriter ink and proper line breaks. Long pages spill onto as many sheets as they need.",
                    color = Desk.dim,
                    fontFamily = Mono.Body,
                    fontSize = 12.sp,
                    lineHeight = 19.sp
                )
                if (error != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(error ?: "", color = Desk.danger, fontFamily = Mono.Body, fontSize = 12.sp)
                }
                Spacer(Modifier.height(16.dp))
            }

            // actions
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 10.dp, bottom = 12.dp).navigationBarsPadding()) {
                PrimaryAction(
                    label = if (busy) "Printing…" else if (isArchive) "Share the box as PDF" else "Share PDF",
                    enabled = !busy,
                    onClick = {
                        launchShare {
                            val file = if (entry != null) Exporter.entryPdf(context, entry, settings, pageSize, night)
                            else Exporter.archivePdf(context, entries, settings, pageSize, night)
                            File_Or_Files.Pdf(file)
                        }
                    }
                )
                if (entry != null) {
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GhostAction("Share images", Modifier.weight(1f), enabled = !busy) {
                            launchShare {
                                File_Or_Files.Images(Exporter.entryImages(context, entry, settings, pageSize, night))
                            }
                        }
                        GhostAction("Share text", Modifier.weight(1f), enabled = !busy) {
                            launchShare { File_Or_Files.Plain(entry.text, entry.title) }
                        }
                    }
                }
            }
        }
    }
}

private sealed interface File_Or_Files {
    data class Pdf(val file: java.io.File) : File_Or_Files
    data class Images(val files: List<java.io.File>) : File_Or_Files
    data class Plain(val text: String, val title: String) : File_Or_Files
}

@Composable
private fun PrimaryAction(label: String, enabled: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(shape)
            .background(if (enabled) Desk.cream else Desk.cream.copy(alpha = 0.4f))
            .clickable(enabled = enabled) { onClick() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        GlyphIcon(Glyph.Share, Color(0xFF16130F), size = 18.dp, stroke = 1.9f)
        Spacer(Modifier.padding(start = 8.dp))
        Text(label, color = Color(0xFF16130F), fontFamily = Mono.Body, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun GhostAction(label: String, modifier: Modifier = Modifier, enabled: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier
            .height(46.dp)
            .clip(shape)
            .border(1.dp, Desk.cream.copy(alpha = if (enabled) 0.45f else 0.2f), shape)
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Desk.cream.copy(alpha = if (enabled) 0.9f else 0.4f), fontFamily = Mono.Body, fontSize = 13.sp)
    }
}

@Composable
private fun ArchivePreview(entries: List<Entry>, pageSize: PageSize) {
    val palette = remember { paletteFor("cream", false) }
    val ink = palette.ink
    val words = entries.sumOf { it.wordCount }
    PaperSheet(
        modifier = Modifier
            .fillMaxHeight()
            .aspectRatio(pageSize.width.toFloat() / pageSize.height.toFloat(), matchHeightConstraintsFirst = true)
            .shadow(14.dp, RoundedCornerShape(4.dp)),
        palette = palette,
        curved = false,
        seed = 42,
        lampIntensity = settingsLamp()
    ) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("Monograph", color = ink.copy(alpha = 0.92f), fontFamily = Mono.Display, fontSize = 30.sp)
            Spacer(Modifier.height(10.dp))
            Text("THE BOX · A COLLECTION OF PAGES", color = ink.copy(alpha = 0.55f), fontFamily = Mono.Body, fontSize = 8.sp, letterSpacing = 1.6.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(14.dp))
            Box(Modifier.fillMaxWidth(0.3f).height(1.dp).background(ink.copy(alpha = 0.25f)))
            Spacer(Modifier.height(18.dp))
            Text("${entries.size} sheets  ·  $words words", color = ink.copy(alpha = 0.68f), fontFamily = Mono.Body, fontSize = 10.sp)
            Spacer(Modifier.height(40.dp))
            Text("PRINTED WITH MONOGRAPH", color = ink.copy(alpha = 0.4f), fontFamily = Mono.Body, fontSize = 8.sp, letterSpacing = 1.4.sp)
        }
    }
}

private fun settingsLamp(): Float = 0.8f
