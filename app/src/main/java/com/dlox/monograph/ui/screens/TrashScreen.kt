package com.dlox.monograph.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dlox.monograph.data.Dates
import com.dlox.monograph.data.Entry
import com.dlox.monograph.ui.components.DeskBackdrop
import com.dlox.monograph.ui.components.GlassIconButton
import com.dlox.monograph.ui.components.Glyph
import com.dlox.monograph.ui.components.GlyphIcon
import com.dlox.monograph.ui.components.PaperTexture
import com.dlox.monograph.ui.theme.Desk
import com.dlox.monograph.ui.theme.Mono
import com.dlox.monograph.ui.theme.paletteFor

@Composable
fun TrashScreen(
    trash: List<Entry>,
    onBack: () -> Unit,
    onRestore: (Entry) -> Unit,
    onDelete: (Entry) -> Unit,
    onEmpty: () -> Unit,
) {
    DeskBackdrop(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassIconButton(Glyph.Back, onClick = onBack, tint = Desk.cream, size = 44.dp)
                Spacer(Modifier.width(6.dp))
                Column(Modifier.weight(1f)) {
                    Text("Recently Deleted", color = Desk.cream, fontFamily = Mono.Body, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("${trash.size} ${if (trash.size == 1) "page" else "pages"}", color = Desk.faint, fontFamily = Mono.Body, fontSize = 11.sp)
                }
                if (trash.isNotEmpty()) {
                    Text(
                        "Empty",
                        color = Desk.danger,
                        fontFamily = Mono.Body,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onEmpty() }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            if (trash.isEmpty()) {
                Column(
                    Modifier.fillMaxSize().padding(horizontal = 36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("Nothing here.", color = Desk.cream, fontFamily = Mono.Display, fontSize = 26.sp)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Pages you remove from the box rest here until you restore them or delete them for good.",
                        color = Desk.dim,
                        fontFamily = Mono.Body,
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(trash, key = { it.id }) { entry ->
                        TrashCard(entry = entry, onRestore = { onRestore(entry) }, onDelete = { onDelete(entry) })
                    }
                    item {
                        Text(
                            "Deleted pages are kept on this device until you remove them or clear the app's storage.",
                            color = Desk.faint,
                            fontFamily = Mono.Body,
                            fontSize = 11.sp,
                            lineHeight = 17.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrashCard(entry: Entry, onRestore: () -> Unit, onDelete: () -> Unit) {
    val palette = paletteFor("cream", false)
    val shape = RoundedCornerShape(14.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .shadow(8.dp, shape, clip = false)
            .clip(shape)
            .background(palette.base)
    ) {
        Box(Modifier.fillMaxWidth()) {
            PaperTexture(Modifier.matchParentSize(), palette, seed = (entry.id.hashCode() and 0x7fffffff) % 9973 + 5, lampIntensity = 0.25f, curved = false)
            Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp)) {
                Text(
                    entry.title,
                    color = palette.ink.copy(alpha = 0.92f),
                    fontFamily = Mono.Body,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    "${Dates.stamp(entry.createdAt)} · deleted ${entry.deletedAt?.let { Dates.shortStamp(it) } ?: ""}",
                    color = palette.ink.copy(alpha = 0.5f),
                    fontFamily = Mono.Body,
                    fontSize = 11.sp
                )
                if (entry.preview.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        entry.preview,
                        color = palette.ink.copy(alpha = 0.68f),
                        fontFamily = Mono.Body,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .background(palette.baseShade.copy(alpha = 0.55f))
                .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(0.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onRestore() }
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlyphIcon(Glyph.Restore, palette.ink.copy(alpha = 0.8f), size = 17.dp)
                Spacer(Modifier.width(7.dp))
                Text("Restore", color = palette.ink, fontFamily = Mono.Body, fontSize = 12.sp)
            }
            Spacer(Modifier.weight(1f))
            Row(
                Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onDelete() }
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlyphIcon(Glyph.Trash, Color(0xFFB4533F), size = 17.dp)
                Spacer(Modifier.width(7.dp))
                Text("Delete forever", color = Color(0xFFB4533F), fontFamily = Mono.Body, fontSize = 12.sp)
            }
        }
    }
}
