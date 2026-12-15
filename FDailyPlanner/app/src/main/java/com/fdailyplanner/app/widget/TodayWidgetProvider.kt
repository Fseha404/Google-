package com.fdailyplanner.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.fdailyplanner.app.FDailyPlannerApp
import com.fdailyplanner.app.R
import com.fdailyplanner.app.data.isDoneOn
import com.fdailyplanner.app.data.occursOn
import com.fdailyplanner.app.ui.MainActivity
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class TodayWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val today = LocalDate.now()
        val data = FDailyPlannerApp.repo.data.value
        val tasks = data.tasks.filter { it.parentId == null && it.occursOn(today) }
            .sortedWith(compareBy({ it.isDoneOn(today) }, { it.time ?: java.time.LocalTime.MAX }, { it.order }))
        val done = tasks.count { it.isDoneOn(today) }
        val lines = if (tasks.isEmpty()) "No tasks for today 🎉" else tasks.take(8).joinToString("\n") { t ->
            val box = if (t.isDoneOn(today)) "☑" else "☐"
            val time = t.time?.let { " ${it.format(DateTimeFormatter.ofPattern("HH:mm"))}" } ?: ""
            "$box$time  ${t.title}"
        } + if (tasks.size > 8) "\n+${tasks.size - 8} more" else ""

        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        for (id in ids) {
            val views = RemoteViews(context.packageName, R.layout.widget_today).apply {
                setTextViewText(R.id.widget_title, "Today · " + today.format(DateTimeFormatter.ofPattern("EEE, MMM d")))
                setTextViewText(R.id.widget_progress, if (tasks.isEmpty()) "" else "$done/${tasks.size}")
                setTextViewText(R.id.widget_tasks, lines)
                setOnClickPendingIntent(R.id.widget_root, open)
            }
            manager.updateAppWidget(id, views)
        }
    }

    companion object {
        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, TodayWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                context.sendBroadcast(
                    Intent(context, TodayWidgetProvider::class.java)
                        .setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids),
                )
            }
        }
    }
}
