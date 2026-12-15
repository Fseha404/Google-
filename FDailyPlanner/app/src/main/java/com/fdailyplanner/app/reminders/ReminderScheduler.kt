package com.fdailyplanner.app.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.fdailyplanner.app.data.PlannerData
import com.fdailyplanner.app.data.nextReminder
import java.time.LocalDateTime
import java.time.ZoneId

object ReminderScheduler {
    const val CHANNEL_ID = "reminders"
    const val EXTRA_TASK_ID = "taskId"
    const val EXTRA_DATE = "date"
    private const val PREFS = "scheduled_alarms"

    private fun pending(context: Context, taskId: Long, date: String?, flags: Int): PendingIntent? {
        val intent = Intent(context, ReminderReceiver::class.java)
            .putExtra(EXTRA_TASK_ID, taskId)
            .apply { if (date != null) putExtra(EXTRA_DATE, date) }
        return PendingIntent.getBroadcast(context, taskId.toInt(), intent, flags or PendingIntent.FLAG_IMMUTABLE)
    }

    fun canExact(context: Context): Boolean {
        val am = context.getSystemService(AlarmManager::class.java)
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
    }

    /** Cancels every alarm this app set and schedules the next reminder of each task. */
    fun rescheduleAll(context: Context, data: PlannerData) {
        val am = context.getSystemService(AlarmManager::class.java)
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.getStringSet("ids", emptySet())!!.forEach { id ->
            pending(context, id.toLong(), null, PendingIntent.FLAG_NO_CREATE)?.let { am.cancel(it); it.cancel() }
        }
        val now = LocalDateTime.now()
        val scheduled = mutableSetOf<String>()
        for (task in data.tasks) {
            val at = task.nextReminder(now) ?: continue
            val occurrence = at.plusMinutes(task.reminderOffset.toLong()).toLocalDate().toString()
            val pi = pending(context, task.id, occurrence, PendingIntent.FLAG_UPDATE_CURRENT)!!
            val millis = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            if (canExact(context)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
            scheduled += task.id.toString()
        }
        prefs.edit().putStringSet("ids", scheduled).apply()
    }
}
