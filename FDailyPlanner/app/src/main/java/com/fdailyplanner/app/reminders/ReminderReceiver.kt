package com.fdailyplanner.app.reminders

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.fdailyplanner.app.FDailyPlannerApp
import com.fdailyplanner.app.R
import com.fdailyplanner.app.data.isDoneOn
import com.fdailyplanner.app.ui.MainActivity
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val repo = FDailyPlannerApp.repo
        val id = intent.getLongExtra(ReminderScheduler.EXTRA_TASK_ID, -1)
        val date = intent.getStringExtra(ReminderScheduler.EXTRA_DATE)
        val task = repo.task(id)
        if (task != null && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            val open = PendingIntent.getActivity(
                context, id.toInt(),
                Intent(context, MainActivity::class.java)
                    .putExtra(MainActivity.EXTRA_OPEN_TASK, id)
                    .putExtra(MainActivity.EXTRA_OPEN_DATE, date)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val done = PendingIntent.getBroadcast(
                context, id.toInt(),
                Intent(context, MarkDoneReceiver::class.java)
                    .putExtra(ReminderScheduler.EXTRA_TASK_ID, id)
                    .putExtra(ReminderScheduler.EXTRA_DATE, date),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val timeText = task.time?.format(DateTimeFormatter.ofPattern("HH:mm")) ?: ""
            val text = listOf(timeText, task.note.lineSequence().firstOrNull().orEmpty())
                .filter { it.isNotBlank() }.joinToString(" · ")
            val n = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(task.title.ifBlank { "Task" })
                .setContentText(text)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setAutoCancel(true)
                .setContentIntent(open)
                .addAction(0, "Mark as done", done)
                .build()
            NotificationManagerCompat.from(context).notify(id.toInt(), n)
        }
        // Schedule the next occurrence of repeating tasks.
        ReminderScheduler.rescheduleAll(context, repo.data.value)
    }
}

class MarkDoneReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(ReminderScheduler.EXTRA_TASK_ID, -1)
        val date = intent.getStringExtra(ReminderScheduler.EXTRA_DATE)?.let(LocalDate::parse)
        val repo = FDailyPlannerApp.repo
        val task = repo.task(id)
        if (task != null && !task.isDoneOn(date)) {
            repo.toggleDone(id, date)
        }
        NotificationManagerCompat.from(context).cancel(id.toInt())
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ReminderScheduler.rescheduleAll(context, FDailyPlannerApp.repo.data.value)
    }
}
