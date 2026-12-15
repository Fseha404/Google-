package com.fdailyplanner.app.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/** True when [task] has an occurrence on [day]. */
fun Task.occursOn(day: LocalDate): Boolean {
    val start = date ?: return false
    if (day.isBefore(start)) return false
    if (repeatEnd != null && day.isAfter(repeatEnd)) return false
    val n = repeatInterval.coerceAtLeast(1)
    return when (repeat) {
        RepeatType.NONE -> day == start
        RepeatType.DAILY -> ChronoUnit.DAYS.between(start, day) % n == 0L
        RepeatType.WEEKLY -> {
            val days = repeatDays.ifEmpty { setOf(start.dayOfWeek) }
            if (day.dayOfWeek !in days) return false
            val w0 = start.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val w1 = day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            ChronoUnit.WEEKS.between(w0, w1) % n == 0L
        }
        RepeatType.MONTHLY -> {
            val months = ChronoUnit.MONTHS.between(start.withDayOfMonth(1), day.withDayOfMonth(1))
            months % n == 0L && day.dayOfMonth == minOf(start.dayOfMonth, day.lengthOfMonth())
        }
        RepeatType.YEARLY -> {
            val years = (day.year - start.year).toLong()
            years % n == 0L && day.month == start.month &&
                day.dayOfMonth == minOf(start.dayOfMonth, day.lengthOfMonth())
        }
    }
}

/** Whether the occurrence of the task on [day] is complete ([day] ignored for one-off tasks). */
fun Task.isDoneOn(day: LocalDate?): Boolean =
    if (repeat == RepeatType.NONE || day == null) done else day in doneDates

fun Task.isRepeating() = repeat != RepeatType.NONE

/** Next reminder moment strictly after [now], or null. */
fun Task.nextReminder(now: LocalDateTime): LocalDateTime? {
    if (!reminder || date == null || time == null) return null
    if (repeat == RepeatType.NONE) {
        if (done) return null
        val at = LocalDateTime.of(date, time).minusMinutes(reminderOffset.toLong())
        return at.takeIf { it.isAfter(now) }
    }
    var day = maxOf(date, now.toLocalDate().minusDays(1))
    repeat(800) {
        if (occursOn(day) && day !in doneDates) {
            val at = LocalDateTime.of(day, time).minusMinutes(reminderOffset.toLong())
            if (at.isAfter(now)) return at
        }
        day = day.plusDays(1)
        if (repeatEnd != null && day.isAfter(repeatEnd)) return null
    }
    return null
}

fun repeatLabel(t: Task): String {
    val n = t.repeatInterval.coerceAtLeast(1)
    return when (t.repeat) {
        RepeatType.NONE -> "Does not repeat"
        RepeatType.DAILY -> if (n == 1) "Every day" else "Every $n days"
        RepeatType.WEEKLY -> {
            val days = t.repeatDays.ifEmpty { setOfNotNull(t.date?.dayOfWeek) }
                .sorted().joinToString(", ") { it.name.take(3).lowercase().replaceFirstChar(Char::uppercase) }
            (if (n == 1) "Every week" else "Every $n weeks") + if (days.isNotEmpty()) " on $days" else ""
        }
        RepeatType.MONTHLY -> if (n == 1) "Every month" else "Every $n months"
        RepeatType.YEARLY -> if (n == 1) "Every year" else "Every $n years"
    } + (t.repeatEnd?.let { " until $it" } ?: "")
}
