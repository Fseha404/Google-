package com.fdailyplanner.app.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.fdailyplanner.app.FDailyPlannerApp
import com.fdailyplanner.app.ui.screens.CalendarScreen
import com.fdailyplanner.app.ui.screens.DayScreen
import com.fdailyplanner.app.ui.screens.FolderScreen
import com.fdailyplanner.app.ui.screens.SearchScreen
import com.fdailyplanner.app.ui.screens.SettingsScreen
import com.fdailyplanner.app.ui.screens.TaskScreen
import com.fdailyplanner.app.ui.theme.FDailyPlannerTheme

class MainActivity : ComponentActivity() {

    private val pendingOpen = mutableStateOf<Pair<Long, String?>?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        readIntent(intent)
        val repo = FDailyPlannerApp.repo
        setContent {
            val data by repo.data.collectAsStateWithLifecycle()
            FDailyPlannerTheme(data.settings) {
                AskNotificationPermission()
                val nav = rememberNavController()
                val open by pendingOpen
                LaunchedEffect(open) {
                    open?.let { (id, date) ->
                        nav.navigate(Routes.task(id, date.toDateOrNull()))
                        pendingOpen.value = null
                    }
                }
                AppNav(nav)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readIntent(intent)
    }

    private fun readIntent(intent: Intent?) {
        val id = intent?.getLongExtra(EXTRA_OPEN_TASK, -1) ?: -1
        if (id > 0) pendingOpen.value = id to intent?.getStringExtra(EXTRA_OPEN_DATE)
    }

    companion object {
        const val EXTRA_OPEN_TASK = "openTask"
        const val EXTRA_OPEN_DATE = "openDate"
    }
}

@Composable
private fun AskNotificationPermission() {
    if (Build.VERSION.SDK_INT < 33) return
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }
}

object Routes {
    const val DAY = "day"
    const val CALENDAR = "calendar"
    const val FOLDERS = "folders"
    const val SETTINGS = "settings"
    const val SEARCH = "search"
    fun task(id: Long, date: java.time.LocalDate?) = "task/$id?date=${date.toArg()}"
    fun folder(id: Long) = "folder/$id"
    const val INBOX_ID = -1L
}

private data class Tab(val route: String, val label: String, val icon: ImageVector, val selectedIcon: ImageVector)

private val tabs = listOf(
    Tab(Routes.DAY, "Today", Icons.Outlined.Today, Icons.Filled.Today),
    Tab(Routes.CALENDAR, "Calendar", Icons.Outlined.CalendarMonth, Icons.Filled.CalendarMonth),
    Tab(Routes.FOLDERS, "Folders", Icons.Outlined.Folder, Icons.Filled.Folder),
    Tab(Routes.SETTINGS, "Settings", Icons.Outlined.Settings, Icons.Filled.Settings),
)

@Composable
private fun AppNav(nav: NavHostController) {
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val showBar = tabs.any { it.route == route }
    Scaffold(
        bottomBar = {
            if (showBar) {
                NavigationBar {
                    tabs.forEach { tab ->
                        val selected = route == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                nav.navigate(tab.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(if (selected) tab.selectedIcon else tab.icon, null) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        val openTask: (Long, java.time.LocalDate?) -> Unit = { id, d -> nav.navigate(Routes.task(id, d)) }
        NavHost(nav, startDestination = Routes.DAY) {
            composable(Routes.DAY) {
                DayScreen(padding, openTask, onSearch = { nav.navigate(Routes.SEARCH) })
            }
            composable(Routes.CALENDAR) { CalendarScreen(padding, openTask) }
            composable(Routes.FOLDERS) {
                FolderScreen(null, padding, openTask, openFolder = { nav.navigate(Routes.folder(it)) },
                    onBack = null, onSearch = { nav.navigate(Routes.SEARCH) })
            }
            composable(
                "folder/{id}",
                arguments = listOf(navArgument("id") { type = NavType.LongType }),
            ) { back ->
                FolderScreen(back.arguments!!.getLong("id"), null, openTask,
                    openFolder = { nav.navigate(Routes.folder(it)) },
                    onBack = { nav.popBackStack() }, onSearch = { nav.navigate(Routes.SEARCH) })
            }
            composable(Routes.SETTINGS) { SettingsScreen(padding) }
            composable(Routes.SEARCH) { SearchScreen(openTask, onBack = { nav.popBackStack() }) }
            composable(
                "task/{id}?date={date}",
                arguments = listOf(
                    navArgument("id") { type = NavType.LongType },
                    navArgument("date") { type = NavType.StringType; defaultValue = "none" },
                ),
            ) { back ->
                TaskScreen(
                    taskId = back.arguments!!.getLong("id"),
                    occurrence = back.arguments!!.getString("date").toDateOrNull(),
                    openTask = openTask,
                    onBack = { nav.popBackStack() },
                )
            }
        }
    }
}
