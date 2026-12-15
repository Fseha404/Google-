package com.fdailyplanner.app.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

enum class RepeatType { NONE, DAILY, WEEKLY, MONTHLY, YEARLY }

enum class Priority { NONE, LOW, MEDIUM, HIGH }

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/**
 * A task. Tasks form a tree through [parentId] (subtasks can have their own subtasks).
 * Only top-level tasks carry a folder; subtasks inherit it from their root.
 */
data class Task(
    val id: Long,
    val title: String,
    val parentId: Long? = null,
    val folderId: Long? = null,
    val note: String = "",
    val date: LocalDate? = null,
    val time: LocalTime? = null,
    val reminder: Boolean = false,
    /** Minutes before [time] the reminder fires. */
    val reminderOffset: Int = 0,
    val repeat: RepeatType = RepeatType.NONE,
    val repeatInterval: Int = 1,
    /** Days of the week for weekly repeats; empty = the weekday of [date]. */
    val repeatDays: Set<DayOfWeek> = emptySet(),
    val repeatEnd: LocalDate? = null,
    val priority: Priority = Priority.NONE,
    /** Completion for non-repeating tasks. */
    val done: Boolean = false,
    /** Completed occurrences of a repeating task. */
    val doneDates: Set<LocalDate> = emptySet(),
    val order: Long = 0,
    val createdAt: Long = System.currentTimeMillis(),
)

data class Folder(
    val id: Long,
    val name: String,
    val parentId: Long? = null,
    val color: Long = 0xFF2E7D6B,
    val order: Long = 0,
)

data class Settings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accent: Int = 0,
    val firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
    val showCompleted: Boolean = true,
    val is24Hour: Boolean = true,
)

data class PlannerData(
    val tasks: List<Task> = emptyList(),
    val folders: List<Folder> = emptyList(),
    val settings: Settings = Settings(),
)

val FolderColors = listOf(
    0xFF2E7D6B, 0xFF1E88E5, 0xFF8E24AA, 0xFFE53935,
    0xFFFB8C00, 0xFFFDD835, 0xFF43A047, 0xFF6D4C41, 0xFF546E7A,
)
