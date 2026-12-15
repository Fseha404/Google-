package com.fdailyplanner.app

import com.fdailyplanner.app.data.PlannerRepository
import com.fdailyplanner.app.data.PlannerData
import com.fdailyplanner.app.data.RepeatType
import com.fdailyplanner.app.data.Task
import com.fdailyplanner.app.data.isDoneOn
import com.fdailyplanner.app.data.nextReminder
import com.fdailyplanner.app.data.occursOn
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class RecurrenceTest {
    private val start = LocalDate.of(2026, 1, 31) // Saturday

    @Test fun oneOff() {
        val t = Task(1, "a", date = start)
        assertTrue(t.occursOn(start))
        assertFalse(t.occursOn(start.plusDays(1)))
    }

    @Test fun dailyEveryThreeDays() {
        val t = Task(1, "a", date = start, repeat = RepeatType.DAILY, repeatInterval = 3)
        assertTrue(t.occursOn(start.plusDays(3)))
        assertFalse(t.occursOn(start.plusDays(4)))
        assertFalse(t.occursOn(start.minusDays(3)))
    }

    @Test fun weeklyOnDays() {
        val t = Task(1, "a", date = start, repeat = RepeatType.WEEKLY, repeatDays = setOf(DayOfWeek.MONDAY, DayOfWeek.SATURDAY))
        assertTrue(t.occursOn(LocalDate.of(2026, 2, 2))) // Monday
        assertFalse(t.occursOn(LocalDate.of(2026, 2, 3)))
        assertTrue(t.occursOn(LocalDate.of(2026, 2, 7)))
    }

    @Test fun biWeekly() {
        val t = Task(1, "a", date = start, repeat = RepeatType.WEEKLY, repeatInterval = 2)
        assertFalse(t.occursOn(start.plusWeeks(1)))
        assertTrue(t.occursOn(start.plusWeeks(2)))
    }

    @Test fun monthlyClampsToMonthEnd() {
        val t = Task(1, "a", date = start, repeat = RepeatType.MONTHLY)
        assertTrue(t.occursOn(LocalDate.of(2026, 2, 28)))
        assertTrue(t.occursOn(LocalDate.of(2026, 4, 30)))
        assertFalse(t.occursOn(LocalDate.of(2026, 4, 29)))
    }

    @Test fun endDate() {
        val t = Task(1, "a", date = start, repeat = RepeatType.DAILY, repeatEnd = start.plusDays(2))
        assertTrue(t.occursOn(start.plusDays(2)))
        assertFalse(t.occursOn(start.plusDays(3)))
    }

    @Test fun perOccurrenceCompletion() {
        val t = Task(1, "a", date = start, repeat = RepeatType.DAILY, doneDates = setOf(start))
        assertTrue(t.isDoneOn(start))
        assertFalse(t.isDoneOn(start.plusDays(1)))
    }

    @Test fun nextReminderSkipsDoneOccurrences() {
        val t = Task(1, "a", date = start, time = LocalTime.of(9, 0), reminder = true, reminderOffset = 15,
            repeat = RepeatType.DAILY, doneDates = setOf(start.plusDays(1)))
        val next = t.nextReminder(LocalDateTime.of(start, LocalTime.of(10, 0)))
        assertEquals(LocalDateTime.of(start.plusDays(2), LocalTime.of(8, 45)), next)
        assertNull(t.copy(reminder = false).nextReminder(LocalDateTime.of(start, LocalTime.MIN)))
    }

    @Test fun jsonRoundTrip() {
        val d = PlannerData(tasks = listOf(Task(1, "a", date = start, time = LocalTime.NOON, repeat = RepeatType.WEEKLY,
            repeatDays = setOf(DayOfWeek.FRIDAY), doneDates = setOf(start), note = "n", createdAt = 5)))
        assertEquals(d, PlannerRepository.fromJson(PlannerRepository.toJson(d)))
    }
}
