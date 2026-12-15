package com.fdailyplanner.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import com.fdailyplanner.app.data.PlannerRepository
import com.fdailyplanner.app.reminders.ReminderScheduler
import com.fdailyplanner.app.widget.TodayWidgetProvider

class FDailyPlannerApp : Application() {

    lateinit var repository: PlannerRepository
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        val channel = NotificationChannel(
            ReminderScheduler.CHANNEL_ID,
            getString(R.string.reminder_channel),
            NotificationManager.IMPORTANCE_HIGH,
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)

        repository = PlannerRepository(this) { data ->
            ReminderScheduler.rescheduleAll(this, data)
            TodayWidgetProvider.refresh(this)
        }
        ReminderScheduler.rescheduleAll(this, repository.data.value)
    }

    companion object {
        lateinit var instance: FDailyPlannerApp
            private set
        val repo get() = instance.repository
    }
}
