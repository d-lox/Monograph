package com.dlox.monograph.data

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.WeekFields
import java.util.Locale

object Dates {
    private val zone: ZoneId get() = ZoneId.systemDefault()

    fun dateOf(ts: Long): LocalDate = Instant.ofEpochMilli(ts).atZone(zone).toLocalDate()

    fun dayKey(ts: Long): String = dateOf(ts).toString()

    fun weekKey(ts: Long): String {
        val d = dateOf(ts)
        val wf = WeekFields.of(Locale.getDefault())
        val week = d.get(wf.weekOfWeekBasedYear())
        val year = d.get(wf.weekBasedYear())
        return "$year-W%02d".format(week)
    }

    fun monthKey(ts: Long): String {
        val d = dateOf(ts)
        return "%04d-%02d".format(d.year, d.monthValue)
    }

    fun groupLabel(ts: Long, grouping: Grouping): String {
        val d = dateOf(ts)
        val today = LocalDate.now()
        val yesterday = today.minusDays(1)
        return when (grouping) {
            Grouping.DAY -> when (d) {
                today -> "Today"
                yesterday -> "Yesterday"
                else -> d.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.getDefault()))
            }
            Grouping.WEEK -> when {
                d == today || d.isAfter(today.minusDays(7)) -> "This week"
                d.isAfter(today.minusDays(14)) -> "Last week"
                else -> {
                    val wf = WeekFields.of(Locale.getDefault())
                    val start = d.with(wf.dayOfWeek(), 1)
                    "Week of " + start.format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))
                }
            }
            Grouping.MONTH -> when {
                d.year == today.year && d.monthValue == today.monthValue -> "This month"
                d.year == today.year && d.monthValue == today.monthValue - 1 -> "Last month"
                else -> d.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
            }
        }
    }

    fun groupKey(ts: Long, grouping: Grouping): String = when (grouping) {
        Grouping.DAY -> dayKey(ts)
        Grouping.WEEK -> weekKey(ts)
        Grouping.MONTH -> monthKey(ts)
    }

    fun stamp(ts: Long): String =
        Instant.ofEpochMilli(ts).atZone(zone)
            .format(DateTimeFormatter.ofPattern("MMM d, yyyy · h:mm a", Locale.getDefault()))

    fun shortStamp(ts: Long): String {
        val d = dateOf(ts)
        val today = LocalDate.now()
        return when (d) {
            today -> "Today · " + Instant.ofEpochMilli(ts).atZone(zone)
                .format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()))
            today.minusDays(1) -> "Yesterday"
            else -> d.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()))
        }
    }

    fun fileStamp(ts: Long): String =
        LocalDateTime.ofInstant(Instant.ofEpochMilli(ts), zone)
            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmm", Locale.getDefault()))

    fun monthTitle(ts: Long): String =
        dateOf(ts).format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
}
