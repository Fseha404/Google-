package com.fdailyplanner.app.ui

import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

fun formatTime(t: LocalTime, is24: Boolean): String =
    t.format(DateTimeFormatter.ofPattern(if (is24) "HH:mm" else "h:mm a", Locale.getDefault()))

fun formatDate(d: LocalDate, today: LocalDate = LocalDate.now()): String = when (d) {
    today -> "Today"
    today.plusDays(1) -> "Tomorrow"
    today.minusDays(1) -> "Yesterday"
    else -> d.format(
        DateTimeFormatter.ofPattern(if (d.year == today.year) "EEE, MMM d" else "EEE, MMM d, yyyy", Locale.getDefault()),
    )
}

fun formatLongDate(d: LocalDate): String =
    d.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.getDefault()))

fun shortDow(d: java.time.DayOfWeek): String = d.getDisplayName(TextStyle.SHORT, Locale.getDefault())
fun narrowDow(d: java.time.DayOfWeek): String = d.getDisplayName(TextStyle.NARROW, Locale.getDefault())

/** Date argument encoding for navigation routes ("none" = no specific occurrence). */
fun LocalDate?.toArg(): String = this?.toString() ?: "none"
fun String?.toDateOrNull(): LocalDate? = this?.takeIf { it != "none" }?.let(LocalDate::parse)
