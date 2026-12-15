package com.fdailyplanner.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fdailyplanner.app.data.Priority
import com.fdailyplanner.app.data.RepeatType
import com.fdailyplanner.app.ui.MainActivity
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.LocalTime

/** Renders the main screens with sample data. Run: ./gradlew recordRoborazziDebug */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class ScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun seed() {
        val r = FDailyPlannerApp.repo
        if (r.data.value.tasks.isNotEmpty()) return
        val today = LocalDate.now()
        val work = r.addFolder("Work", null, 0xFF1E88E5)
        val home = r.addFolder("Home", null, 0xFFFB8C00)
        r.addFolder("Study", null, 0xFF8E24AA)
        val report = r.addTask("Prepare quarterly report", folderId = work, date = today)
        r.updateTask(report) { it.copy(time = LocalTime.of(10, 0), reminder = true, priority = Priority.HIGH, note = "Numbers from finance") }
        listOf("Collect sales data", "Draft charts", "Write summary", "Send to team").forEachIndexed { i, s ->
            val id = r.addTask(s, parentId = report)
            if (i < 2) r.toggleDone(id, null)
        }
        val gym = r.addTask("Morning workout", folderId = home, date = today.minusDays(3))
        r.updateTask(gym) { it.copy(time = LocalTime.of(7, 0), repeat = RepeatType.DAILY) }
        r.toggleDone(gym, today)
        val call = r.addTask("Call the dentist", folderId = home, date = today)
        r.updateTask(call) { it.copy(time = LocalTime.of(14, 30), priority = Priority.MEDIUM) }
        r.addTask("Buy groceries", folderId = home, date = today)
        r.addTask("Read 20 pages", date = today)
        r.addTask("Pay electricity bill", date = today.minusDays(1))
        r.addTask("Team meeting", folderId = work, date = today.plusDays(1))
        r.addTask("Plan weekend trip", date = today.plusDays(2))
    }

    @Test fun screens() {
        compose.runOnUiThread { seed() }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("screenshots/1_today.png")
        compose.onNodeWithText("Prepare quarterly report").performClick()
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("screenshots/2_task.png")
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithText("Calendar").performClick()
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("screenshots/3_calendar.png")
        compose.onNodeWithText("Folders").performClick()
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("screenshots/4_folders.png")
        compose.onNodeWithText("Home").performClick()
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("screenshots/5_folder.png")
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithText("Settings").performClick()
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("screenshots/6_settings.png")
    }
}
