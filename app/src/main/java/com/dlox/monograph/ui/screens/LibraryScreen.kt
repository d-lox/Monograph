package com.dlox.monograph.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dlox.monograph.data.AppSettings
import com.dlox.monograph.data.Dates
import com.dlox.monograph.data.Entry
import com.dlox.monograph.data.Grouping
import com.dlox.monograph.data.MonographStore
import com.dlox.monograph.ui.components.DeskBackdrop
import com.dlox.monograph.ui.components.GlassIconButton
import com.dlox.monograph.ui.components.Glyph
import com.dlox.monograph.ui.components.GlyphIcon
import com.dlox.monograph.ui.components.JournalCalendar
import com.dlox.monograph.ui.components.MonoSheet
import com.dlox.monograph.ui.components.PaperLabel
import com.dlox.monograph.ui.components.PaperTexture
import com.dlox.monograph.ui.theme.Desk
import com.dlox.monograph.ui.theme.Mono
import com.dlox.monograph.ui.theme.paletteFor
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LibraryScreen(
    entries: List<Entry>,
    trashCount: Int,
    settings: AppSettings,
    store: MonographStore,
    onOpen: (Entry) -> Unit,
    onNew: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTrash: () -> Unit,
    onExport: (Entry) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var menuEntry by remember { mutableStateOf<Entry?>(null) }
    val grouping = settings.grouping
    val today = remember { LocalDate.now() }
    var calMonth by remember { mutableStateOf(YearMonth.from(today)) }
    var selectedDate by remember { mutableStateOf<LocalDate?>(null) }

    val searched = remember(entries, query) {
        if (query.isBlank()) entries
        else entries.filter {
            it.text.contains(query, ignoreCase = true) || it.title.contains(query, ignoreCase = true)
        }
    }
    val filtered = remember(searched, selectedDate) {
        if (selectedDate == null) searched
        else searched.filter { Dates.dateOf(it.updatedAt) == selectedDate }
    }
    val markedDays = remember(entries) { entries.map { Dates.dateOf(it.updatedAt) }.toSet() }
    val pinned = remember(filtered) { filtered.filter { it.pinned } }
    val grouped = remember(filtered, grouping) {
        filtered.filter { !it.pinned }
            .groupBy { Dates.groupKey(it.updatedAt, grouping) }
            .entries
            .sortedByDescending { group -> group.value.maxOf { it.updatedAt } }
            .map { (key, list) ->
                Triple(key, Dates.groupLabel(list.maxOf { it.updatedAt }, grouping), list.sortedByDescending { it.updatedAt })
            }
    }

    val totalWords = remember(entries) { entries.sumOf { it.wordCount } }
    val streak = remember(entries) { streakOf(entries) }
    val todayLabel = remember(today) { today.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.getDefault())) }

    DeskBackdrop(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // ---------------------------------------------------------- header
            Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(top = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        PaperLabel("PAPER & INK", Desk.faint)
                        Spacer(Modifier.height(3.dp))
                        Text("Monograph", color = Desk.cream, fontFamily = Mono.Display, fontSize = 33.sp)
                        Spacer(Modifier.height(4.dp))
                        Text(todayLabel, color = Desk.dim.copy(alpha = 0.75f), fontFamily = Mono.Body, fontSize = 12.sp)
                    }
                    if (trashCount > 0) {
                        GlassIconButton(Glyph.Trash, onClick = onOpenTrash, tint = Desk.cream)
                    }
                    GlassIconButton(Glyph.Settings, onClick = onOpenSettings, tint = Desk.cream)
                }

                Spacer(Modifier.height(16.dp))

                // stats strip
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatPill("$streak", if (streak == 1) "day streak" else "day streak", Modifier.weight(1f), accent = streak > 0)
                    StatPill(formatCount(entries.size), "sheets", Modifier.weight(1f))
                    StatPill(formatCount(totalWords), "words", Modifier.weight(1f))
                }

                Spacer(Modifier.height(14.dp))

                // search
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Desk.charcoal)
                        .border(1.dp, Desk.line, RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlyphIcon(Glyph.Search, Desk.dim, size = 18.dp)
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text("Search the box…", color = Desk.faint, fontFamily = Mono.Body, fontSize = 13.sp)
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = TextStyle(color = Desk.cream, fontFamily = Mono.Body, fontSize = 13.sp),
                            cursorBrush = SolidColor(Desk.moss),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (query.isNotEmpty()) {
                        Box(
                            Modifier.size(28.dp).clip(CircleShape).clickable { query = "" },
                            contentAlignment = Alignment.Center
                        ) {
                            GlyphIcon(Glyph.Close, Desk.dim, size = 15.dp)
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // grouping switch
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                        Grouping.entries.forEach { g ->
                            GroupTab(
                                label = g.label,
                                selected = grouping == g,
                                onClick = { store.updateSettings { it.copy(grouping = g) } }
                            )
                        }
                    }
                    Text(
                        text = "${filtered.size} ${if (filtered.size == 1) "sheet" else "sheets"}",
                        color = Desk.faint,
                        fontFamily = Mono.Body,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp
                    )
                }
                Spacer(Modifier.height(6.dp))
            }

            // ------------------------------------------------------------ list
            if (entries.isEmpty()) {
                EmptyBox(
                    title = "A little room for wonder.",
                    body = "The box is empty. Start a page and let the machine do the rest.",
                    action = "Start writing",
                    onAction = onNew,
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Calendar: pages are filed by the day they were last written.
                    item(key = "calendar") {
                        JournalCalendar(
                            month = calMonth,
                            selectedDate = selectedDate,
                            markedDays = markedDays,
                            today = today,
                            onMonthChange = { calMonth = it },
                            onSelectDate = { d -> selectedDate = if (selectedDate == d) null else d },
                            onJumpToday = {
                                calMonth = YearMonth.from(today)
                                selectedDate = if (selectedDate == today) null else today
                            },
                            onClearSelection = { selectedDate = null }
                        )
                    }
                    if (filtered.isEmpty()) {
                        item(key = "empty-filter") {
                            val day = selectedDate
                            FilterEmptyRow(
                                message = when {
                                    day != null && query.isNotBlank() ->
                                        "No page on ${Dates.dayTitle(day)} mentions “$query”."
                                    day != null ->
                                        "No pages on ${Dates.dayTitle(day)} yet."
                                    else -> "No page mentions “$query”."
                                },
                                action = if (selectedDate != null) "Clear filter" else "Clear search",
                                onAction = {
                                    if (selectedDate != null) {
                                        selectedDate = null
                                        query = ""
                                    } else {
                                        query = ""
                                    }
                                }
                            )
                        }
                    } else {
                        if (pinned.isNotEmpty()) {
                            item(key = "pinned-header") {
                                SectionHeader("Pinned", pinned.size)
                            }
                            items(pinned, key = { "pin-${it.id}" }) { entry ->
                                EntryCard(
                                    entry = entry,
                                    paletteTone = settings.paperTone,
                                    onClick = { onOpen(entry) },
                                    onLongClick = { menuEntry = entry }
                                )
                            }
                        }
                        grouped.forEach { (key, label, list) ->
                            item(key = "header-$key") {
                                SectionHeader(label, list.size)
                            }
                            items(list, key = { it.id }) { entry ->
                                EntryCard(
                                    entry = entry,
                                    paletteTone = settings.paperTone,
                                    onClick = { onOpen(entry) },
                                    onLongClick = { menuEntry = entry }
                                )
                            }
                        }
                    }
                }
            }
        }

        // ---------------------------------------------------------------- FAB
        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 18.dp)
                .shadow(12.dp, RoundedCornerShape(28.dp))
                .clip(RoundedCornerShape(28.dp))
                .background(Desk.cream)
                .clickable { onNew() }
                .padding(horizontal = 22.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlyphIcon(Glyph.Plus, Color(0xFF16130F), size = 18.dp, stroke = 2f)
            Spacer(Modifier.width(8.dp))
            Text("New page", color = Color(0xFF16130F), fontFamily = Mono.Body, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
    }

    val selected = menuEntry
    MonoSheet(
        visible = selected != null,
        onDismiss = { menuEntry = null },
        title = selected?.title ?: "",
        subtitle = selected?.let { "Last edited ${Dates.stamp(it.updatedAt)}" }
    ) {
        if (selected != null) {
            MoreSheetContent(
                entry = selected,
                onExport = { menuEntry = null; onExport(selected) },
                onPin = { store.togglePin(selected.id); menuEntry = null },
                onDuplicate = {
                    val copy = store.createEntry(selected.text)
                    menuEntry = null
                    onOpen(copy)
                },
                onTrash = { store.moveToTrash(selected.id); menuEntry = null }
            )
        }
    }
}

// ---------------------------------------------------------------- components

@Composable
private fun StatPill(value: String, label: String, modifier: Modifier = Modifier, accent: Boolean = false) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Desk.charcoal.copy(alpha = 0.75f))
            .border(1.dp, Desk.line.copy(alpha = 0.9f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (accent) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(Desk.moss))
                Spacer(Modifier.width(6.dp))
            }
            Text(value, color = Desk.cream, fontFamily = Mono.Body, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(4.dp))
        Text(label.uppercase(), color = Desk.faint, fontFamily = Mono.Body, fontSize = 10.sp, letterSpacing = 1.4.sp)
    }
}

@Composable
private fun GroupTab(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) Desk.cream.copy(alpha = 0.12f) else Color.Transparent)
            .border(1.dp, if (selected) Desk.cream.copy(alpha = 0.55f) else Desk.line, RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(
            label,
            color = if (selected) Desk.cream else Desk.dim,
            fontFamily = Mono.Body,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun SectionHeader(label: String, count: Int) {
    Row(
        Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label.uppercase(), color = Desk.dim, fontFamily = Mono.Body, fontSize = 11.sp, letterSpacing = 1.8.sp)
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f).height(1.dp).background(Desk.line.copy(alpha = 0.7f)))
        Spacer(Modifier.width(10.dp))
        Text("$count", color = Desk.faint, fontFamily = Mono.Body, fontSize = 11.sp)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EntryCard(
    entry: Entry,
    paletteTone: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val palette = paletteFor(paletteTone, entry.night)
    val shape = RoundedCornerShape(14.dp)
    val rotation = ((entry.id.hashCode() and 0x7fffffff) % 5 - 2) * 0.22f

    Box(
        Modifier
            .fillMaxWidth()
            .graphicsLayer { rotationZ = rotation }
            .shadow(8.dp, shape, clip = false)
            .clip(shape)
            .background(palette.base)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        PaperTexture(
            modifier = Modifier.matchParentSize(),
            palette = palette,
            seed = (entry.id.hashCode() and 0x7fffffff) % 9973 + 3,
            lampIntensity = 0.35f,
            curved = false
        )
        // paper edge highlight
        Box(
            Modifier
                .matchParentSize()
                .border(1.dp, Color.White.copy(alpha = 0.10f), shape)
        )
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = entry.title,
                    color = palette.ink.copy(alpha = 0.94f),
                    fontFamily = Mono.Body,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                    lineHeight = 23.sp
                )
                if (entry.pinned) {
                    Spacer(Modifier.width(8.dp))
                    GlyphIcon(Glyph.Pin, palette.ink.copy(alpha = 0.5f), size = 15.dp)
                }
                if (entry.night) {
                    Spacer(Modifier.width(8.dp))
                    GlyphIcon(Glyph.Moon, palette.ink.copy(alpha = 0.6f), size = 15.dp)
                }
            }
            if (entry.preview.isNotEmpty() || entry.isEmpty) {
                Spacer(Modifier.height(7.dp))
                Text(
                    text = entry.preview.ifEmpty { "A blank sheet." },
                    color = palette.ink.copy(alpha = if (entry.isEmpty) 0.4f else 0.72f),
                    fontFamily = Mono.Body,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Edited ${Dates.shortStamp(entry.updatedAt)}",
                    color = palette.ink.copy(alpha = 0.5f),
                    fontFamily = Mono.Body,
                    fontSize = 11.sp,
                    letterSpacing = 0.5.sp,
                    maxLines = 1
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "${formatCount(entry.wordCount)} ${if (entry.wordCount == 1) "word" else "words"}",
                    color = palette.ink.copy(alpha = 0.5f),
                    fontFamily = Mono.Body,
                    fontSize = 11.sp,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}

@Composable
private fun FilterEmptyRow(
    message: String,
    action: String,
    onAction: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 34.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = message,
            color = Desk.dim,
            fontFamily = Mono.Body,
            fontSize = 13.sp,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(14.dp))
        Box(
            Modifier
                .clip(RoundedCornerShape(20.dp))
                .border(1.dp, Desk.cream.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                .clickable { onAction() }
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(action, color = Desk.cream, fontFamily = Mono.Body, fontSize = 12.sp)
        }
    }
}

@Composable
private fun EmptyBox(
    title: String,
    body: String,
    action: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = title,
            color = Desk.cream,
            fontFamily = Mono.Display,
            fontSize = 26.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = body,
            color = Desk.dim,
            fontFamily = Mono.Body,
            fontSize = 13.sp,
            lineHeight = 20.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        Box(
            Modifier
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, Desk.cream.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
                .clickable { onAction() }
                .padding(horizontal = 20.dp, vertical = 11.dp)
        ) {
            Text(action, color = Desk.cream, fontFamily = Mono.Body, fontSize = 13.sp)
        }
    }
}

private fun streakOf(entries: List<Entry>): Int {
    if (entries.isEmpty()) return 0
    val days = entries.map { Dates.dateOf(it.updatedAt) }.toSet()
    var cursor = LocalDate.now()
    if (cursor !in days) {
        cursor = cursor.minusDays(1)
        if (cursor !in days) return 0
    }
    var count = 0
    while (cursor in days) {
        count++
        cursor = cursor.minusDays(1)
    }
    return count
}
