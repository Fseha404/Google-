package com.fdailyplanner.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fdailyplanner.app.FDailyPlannerApp
import com.fdailyplanner.app.data.ThemeMode
import com.fdailyplanner.app.reminders.ReminderScheduler
import com.fdailyplanner.app.ui.components.SectionHeader
import com.fdailyplanner.app.ui.theme.Accents
import java.time.DayOfWeek
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(outer: PaddingValues) {
    val repo = FDailyPlannerApp.repo
    val data by repo.data.collectAsStateWithLifecycle()
    val s = data.settings
    val context = LocalContext.current

    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openOutputStream(uri)!!.use { it.write(repo.exportJson().toByteArray()) }
        }.onSuccess { Toast.makeText(context, "Backup saved", Toast.LENGTH_SHORT).show() }
            .onFailure { Toast.makeText(context, "Backup failed: ${it.message}", Toast.LENGTH_LONG).show() }
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        runCatching {
            val text = context.contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() }
            repo.importJson(text)
        }.onSuccess { Toast.makeText(context, "Backup restored", Toast.LENGTH_SHORT).show() }
            .onFailure { Toast.makeText(context, "Not a valid backup file", Toast.LENGTH_LONG).show() }
    }

    Scaffold(
        modifier = Modifier.padding(bottom = outer.calculateBottomPadding()),
        contentWindowInsets = WindowInsets(0),
        topBar = { TopAppBar(title = { Text("Settings", fontWeight = FontWeight.SemiBold) }) },
    ) { inner ->
        LazyColumn(Modifier.fillMaxSize().padding(inner), contentPadding = PaddingValues(bottom = 32.dp)) {
            item { SectionHeader("Appearance") }
            item {
                ListItem(
                    leadingContent = { Icon(Icons.Outlined.DarkMode, null) },
                    headlineContent = { Text("Theme") },
                    supportingContent = {
                        SingleChoiceSegmentedButtonRow(Modifier.padding(top = 8.dp)) {
                            ThemeMode.entries.forEachIndexed { i, m ->
                                SegmentedButton(
                                    selected = s.themeMode == m,
                                    onClick = { repo.updateSettings { it.copy(themeMode = m) } },
                                    shape = SegmentedButtonDefaults.itemShape(i, ThemeMode.entries.size),
                                ) { Text(m.name.lowercase().replaceFirstChar(Char::uppercase)) }
                            }
                        }
                    },
                )
            }
            item {
                ListItem(
                    headlineContent = { Text("Accent colour") },
                    supportingContent = {
                        FlowRow(
                            Modifier.padding(top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Accents.forEachIndexed { i, a ->
                                val isDynamic = i == Accents.lastIndex
                                if (isDynamic && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return@forEachIndexed
                                Box(
                                    Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isDynamic) androidx.compose.ui.graphics.Brush.sweepGradient(
                                                listOf(Color(0xFFE57373), Color(0xFFFFD54F), Color(0xFF81C784), Color(0xFF64B5F6), Color(0xFFE57373)),
                                            ) else androidx.compose.ui.graphics.SolidColor(a.color),
                                        )
                                        .border(2.dp, if (s.accent == i) MaterialTheme.colorScheme.onSurface else Color.Transparent, CircleShape)
                                        .clickable { repo.updateSettings { it.copy(accent = i) } },
                                    contentAlignment = Alignment.Center,
                                ) { if (s.accent == i) Icon(Icons.Filled.Check, a.name, tint = Color.White) }
                            }
                        }
                    },
                )
            }

            item { SectionHeader("Planner") }
            item {
                ListItem(
                    leadingContent = { Icon(Icons.Outlined.DateRange, null) },
                    headlineContent = { Text("Week starts on") },
                    supportingContent = {
                        SingleChoiceSegmentedButtonRow(Modifier.padding(top = 8.dp)) {
                            listOf(DayOfWeek.MONDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY).forEachIndexed { i, d ->
                                SegmentedButton(
                                    selected = s.firstDayOfWeek == d,
                                    onClick = { repo.updateSettings { it.copy(firstDayOfWeek = d) } },
                                    shape = SegmentedButtonDefaults.itemShape(i, 3),
                                ) { Text(d.name.lowercase().replaceFirstChar(Char::uppercase)) }
                            }
                        }
                    },
                )
            }
            item {
                SwitchItem(Icons.Outlined.AccessTime, "24-hour clock", null, s.is24Hour) { v ->
                    repo.updateSettings { it.copy(is24Hour = v) }
                }
            }
            item {
                SwitchItem(Icons.Outlined.TaskAlt, "Show completed tasks", "Keep finished tasks visible in lists", s.showCompleted) { v ->
                    repo.updateSettings { it.copy(showCompleted = v) }
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                item {
                    val exact = ReminderScheduler.canExact(context)
                    ListItem(
                        leadingContent = { Icon(Icons.Outlined.Alarm, null) },
                        headlineContent = { Text("Exact reminders") },
                        supportingContent = {
                            Text(if (exact) "Allowed – reminders fire on time" else "Not allowed – reminders may be a few minutes late. Tap to allow.")
                        },
                        modifier = Modifier.clickable {
                            context.startActivity(
                                Intent(AndroidSettings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")),
                            )
                        },
                    )
                }
            }

            item { SectionHeader("Backup") }
            item {
                ListItem(
                    leadingContent = { Icon(Icons.Outlined.Upload, null) },
                    headlineContent = { Text("Export backup") },
                    supportingContent = { Text("Save all tasks, folders and settings to a file") },
                    modifier = Modifier.clickable { exporter.launch("fdailyplanner-${LocalDate.now()}.json") },
                )
            }
            item {
                ListItem(
                    leadingContent = { Icon(Icons.Outlined.Download, null) },
                    headlineContent = { Text("Restore backup") },
                    supportingContent = { Text("Replace current data with a backup file") },
                    modifier = Modifier.clickable { importer.launch(arrayOf("application/json", "text/plain", "*/*")) },
                )
            }

            item { SectionHeader("Statistics") }
            item {
                val top = data.tasks.filter { it.parentId == null }
                val oneOff = top.filter { it.repeat == com.fdailyplanner.app.data.RepeatType.NONE }
                ListItem(
                    leadingContent = { Icon(Icons.Outlined.Info, null) },
                    headlineContent = { Text("${top.size} tasks · ${data.folders.size} folders") },
                    supportingContent = {
                        Text("${oneOff.count { it.done }} of ${oneOff.size} one-off tasks completed · " +
                            "${top.sumOf { it.doneDates.size }} repeating occurrences done")
                    },
                )
            }
            item {
                ListItem(
                    headlineContent = { Text("FDailyPlanner 1.0") },
                    supportingContent = { Text("An educational daily planner. Data is stored only on this device.") },
                )
            }
        }
    }
}

@Composable
private fun SwitchItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String?,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    ListItem(
        leadingContent = { Icon(icon, null) },
        headlineContent = { Text(title) },
        supportingContent = subtitle?.let { { Text(it) } },
        trailingContent = { Switch(checked, onCheckedChange = onChange) },
        modifier = Modifier.clickable { onChange(!checked) },
    )
}
