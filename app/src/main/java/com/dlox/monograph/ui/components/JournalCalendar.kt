package com.dlox.monograph.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dlox.monograph.data.Dates
import com.dlox.monograph.ui.theme.Desk
import com.dlox.monograph.ui.theme.Mono
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * The journal calendar for the box: browse pages by the day they were last written.
 * Days with pages carry a small moss dot; the selected day is inked in cream.
 */
@Composable
fun JournalCalendar(
    month: YearMonth,
    selectedDate: LocalDate?,
    markedDays: Set<LocalDate>,
    today: LocalDate,
    onMonthChange: (YearMonth) -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onJumpToday: () -> Unit,
    onClearSelection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Desk.charcoal.copy(alpha = 0.82f))
            .border(1.dp, Desk.line.copy(alpha = 0.95f), shape)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        // ---------------------------------------------------------- month header
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            CalArrow(Glyph.ChevronLeft) { onMonthChange(month.minusMonths(1)) }
            Text(
                text = month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())),
                color = Desk.cream,
                fontFamily = Mono.Body,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            CalArrow(Glyph.ChevronRight) { onMonthChange(month.plusMonths(1)) }
            Spacer(Modifier.width(4.dp))
            Box(
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, Desk.cream.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                    .clickable { onJumpToday() }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    "Today",
                    color = Desk.cream.copy(alpha = 0.85f),
                    fontFamily = Mono.Body,
                    fontSize = 10.sp,
                    letterSpacing = 0.6.sp
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        // ---------------------------------------------------------- weekday row
        Row(Modifier.fillMaxWidth()) {
            listOf("M", "T", "W", "T", "F", "S", "S").forEach { label ->
                Text(
                    text = label,
                    color = Desk.faint,
                    fontFamily = Mono.Body,
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(2.dp))

        // ------------------------------------------------------------- day grid
        val leading = month.atDay(1).dayOfWeek.value - 1   // Monday-first week
        val cells = ArrayList<LocalDate?>()
        repeat(leading) { cells.add(null) }
        for (d in 1..month.lengthOfMonth()) cells.add(month.atDay(d))
        while (cells.size % 7 != 0) cells.add(null)
        cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { date ->
                    DayCell(
                        date = date,
                        selected = date != null && date == selectedDate,
                        isToday = date != null && date == today,
                        hasEntry = date != null && date in markedDays,
                        modifier = Modifier.weight(1f),
                        onClick = date?.let { d -> { onSelectDate(d) } }
                    )
                }
            }
        }

        // ------------------------------------------------------ selected day bar
        if (selectedDate != null) {
            Spacer(Modifier.height(4.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(Desk.line.copy(alpha = 0.8f)))
            Spacer(Modifier.height(7.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = Dates.dayTitle(selectedDate),
                    color = Desk.cream.copy(alpha = 0.85f),
                    fontFamily = Mono.Body,
                    fontSize = 11.sp,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Show all",
                    color = Desk.moss,
                    fontFamily = Mono.Body,
                    fontSize = 11.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onClearSelection() }
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun CalArrow(glyph: Glyph, onClick: () -> Unit) {
    Box(
        Modifier
            .size(30.dp)
            .clip(CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        GlyphIcon(glyph, Desk.cream.copy(alpha = 0.75f), size = 16.dp)
    }
}

@Composable
private fun DayCell(
    date: LocalDate?,
    selected: Boolean,
    isToday: Boolean,
    hasEntry: Boolean,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    Box(
        modifier
            .height(34.dp)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        contentAlignment = Alignment.Center
    ) {
        if (date != null) {
            Box(
                Modifier
                    .size(29.dp)
                    .clip(CircleShape)
                    .background(if (selected) Desk.cream else Color.Transparent)
                    .then(
                        if (isToday && !selected)
                            Modifier.border(1.dp, Desk.cream.copy(alpha = 0.55f), CircleShape)
                        else Modifier
                    ),
                contentAlignment = Alignment.TopCenter
            ) {
                Text(
                    text = date.dayOfMonth.toString(),
                    color = when {
                        selected -> Color(0xFF16130F)
                        isToday -> Desk.cream
                        else -> Desk.cream.copy(alpha = 0.78f)
                    },
                    fontFamily = Mono.Body,
                    fontSize = 12.sp,
                    fontWeight = if (selected || isToday) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.padding(top = 3.dp)
                )
                if (hasEntry) {
                    Box(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 3.dp)
                            .size(3.5.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    selected -> Color(0xFF16130F).copy(alpha = 0.75f)
                                    isToday -> Desk.cream
                                    else -> Desk.moss
                                }
                            )
                    )
                }
            }
        }
    }
}
