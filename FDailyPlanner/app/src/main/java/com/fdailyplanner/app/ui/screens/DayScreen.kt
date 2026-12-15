package com.fdailyplanner.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fdailyplanner.app.FDailyPlannerApp
import com.fdailyplanner.app.data.PlannerData
import com.fdailyplanner.app.data.RepeatType
import com.fdailyplanner.app.data.Task
import com.fdailyplanner.app.data.isDoneOn
import com.fdailyplanner.app.data.occursOn
import com.fdailyplanner.app.ui.components.EmptyState
import com.fdailyplanner.app.ui.components.PickDateDialog
import com.fdailyplanner.app.ui.components.SectionHeader
import com.fdailyplanner.app.ui.components.TaskRow
import com.fdailyplanner.app.ui.components.TextInputDialog
import com.fdailyplanner.app.ui.components.taskComparator
import com.fdailyplanner.app.ui.formatDate
import com.fdailyplanner.app.ui.formatLongDate
import com.fdailyplanner.app.ui.narrowDow
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** Top-level tasks scheduled on [day], including occurrences of repeating tasks. */
fun tasksOn(data: PlannerData, day: LocalDate): List<Task> =
    data.tasks.filter { it.parentId == null && it.occursOn(day) }

fun overdue(data: PlannerData, today: LocalDate): List<Task> =
    data.tasks.filter {
        it.parentId == null && it.repeat == RepeatType.NONE && !it.done && it.date != null && it.date < today
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayScreen(
    outer: PaddingValues,
    openTask: (Long, LocalDate?) -> Unit,
    onSearch: () -> Unit,
) {
    val repo = FDailyPlannerApp.repo
    val data by repo.data.collectAsStateWithLifecycle()
    val today = LocalDate.now()
    var dayEpoch by rememberSaveable { mutableLongStateOf(today.toEpochDay()) }
    val day = LocalDate.ofEpochDay(dayEpoch)
    var adding by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf(false) }
    var completedOpen by rememberSaveable { mutableStateOf(true) }

    val list = tasksOn(data, day).sortedWith(taskComparator(day))
    val open = list.filterNot { it.isDoneOn(day) }
    val completed = list.filter { it.isDoneOn(day) }
    val late = if (day == today) overdue(data, today).sortedBy { it.date } else emptyList()

    Scaffold(
        modifier = Modifier.padding(bottom = outer.calculateBottomPadding()),
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(formatDate(day, today), fontWeight = FontWeight.SemiBold)
                        Text(
                            formatLongDate(day),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    if (day != today) TextButton(onClick = { dayEpoch = today.toEpochDay() }) { Text("Today") }
                    IconButton(onClick = { picking = true }) { Icon(Icons.Outlined.EditCalendar, "Pick date") }
                    IconButton(onClick = onSearch) { Icon(Icons.Outlined.Search, "Search") }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { adding = true }) { Icon(Icons.Filled.Add, "Add task") }
        },
    ) { inner ->
        LazyColumn(
            Modifier
                .fillMaxSize()
                .padding(inner)
                .pointerInput(Unit) {
                    var total = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { total = 0f },
                        onDragEnd = {
                            if (total < -120) dayEpoch += 1 else if (total > 120) dayEpoch -= 1
                        },
                    ) { _, dx -> total += dx }
                },
            contentPadding = PaddingValues(bottom = 96.dp),
        ) {
            item {
                WeekStrip(data, day, today) { dayEpoch = it.toEpochDay() }
            }
            item { DayProgress(done = completed.size, total = list.size) }

            if (late.isNotEmpty()) {
                item { SectionHeader("Overdue (${late.size})") }
                items(late, key = { "late-${it.id}" }) { t ->
                    TaskRow(t, t.date, data, onToggle = { repo.toggleDone(t.id, t.date) },
                        onClick = { openTask(t.id, t.date) }, showDate = true)
                }
            }

            if (list.isEmpty() && late.isEmpty()) {
                item {
                    EmptyState(Icons.Outlined.EventAvailable, "Nothing planned", "Tap + to add a task for ${formatDate(day, today).lowercase()}")
                }
            }
            if (open.isNotEmpty()) {
                item { SectionHeader("Tasks (${open.size})") }
                items(open, key = { "open-${it.id}" }) { t ->
                    TaskRow(t, day, data, onToggle = { repo.toggleDone(t.id, day) }, onClick = { openTask(t.id, day) })
                }
            }
            if (completed.isNotEmpty() && data.settings.showCompleted) {
                item {
                    SectionHeader(
                        "Completed (${completed.size})",
                        Modifier.clickable { completedOpen = !completedOpen },
                    ) {
                        Icon(if (completedOpen) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null)
                    }
                }
                if (completedOpen) {
                    items(completed, key = { "done-${it.id}" }) { t ->
                        TaskRow(t, day, data, onToggle = { repo.toggleDone(t.id, day) }, onClick = { openTask(t.id, day) })
                    }
                }
            }
        }
    }

    if (adding) {
        TextInputDialog(
            title = "New task · ${formatDate(day, today)}",
            onDismiss = { adding = false },
            onConfirm = { title ->
                adding = false
                repo.addTask(title, date = day)
            },
        )
    }
    if (picking) {
        PickDateDialog(day, onDismiss = { picking = false }) {
            picking = false
            dayEpoch = it.toEpochDay()
        }
    }
}

@Composable
private fun WeekStrip(data: PlannerData, selected: LocalDate, today: LocalDate, onSelect: (LocalDate) -> Unit) {
    val start = selected.with(TemporalAdjusters.previousOrSame(data.settings.firstDayOfWeek))
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = { onSelect(selected.minusWeeks(1)) }, modifier = Modifier.size(32.dp)) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Previous week")
        }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceEvenly) {
            for (i in 0 until 7) {
                val d = start.plusDays(i.toLong())
                val isSel = d == selected
                val tasks = tasksOn(data, d)
                val allDone = tasks.isNotEmpty() && tasks.all { it.isDoneOn(d) }
                val bg = when {
                    isSel -> MaterialTheme.colorScheme.primary
                    d == today -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surface
                }
                val fg = when {
                    isSel -> MaterialTheme.colorScheme.onPrimary
                    d == today -> MaterialTheme.colorScheme.onPrimaryContainer
                    else -> MaterialTheme.colorScheme.onSurface
                }
                Column(
                    Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(bg)
                        .clickable { onSelect(d) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(narrowDow(d.dayOfWeek), style = MaterialTheme.typography.labelSmall, color = fg)
                    Text("${d.dayOfMonth}", style = MaterialTheme.typography.titleMedium, color = fg, fontWeight = FontWeight.SemiBold)
                    Box(
                        Modifier
                            .padding(top = 2.dp)
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    tasks.isEmpty() -> androidx.compose.ui.graphics.Color.Transparent
                                    allDone -> fg.copy(alpha = 0.4f)
                                    else -> if (isSel) fg else MaterialTheme.colorScheme.primary
                                },
                            ),
                    )
                }
            }
        }
        IconButton(onClick = { onSelect(selected.plusWeeks(1)) }, modifier = Modifier.size(32.dp)) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next week")
        }
    }
}

@Composable
private fun DayProgress(done: Int, total: Int) {
    AnimatedVisibility(total > 0) {
        Surface(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
        ) {
            Column(Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (done == total) "All done! 🎉" else "$done of $total completed",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        "${if (total == 0) 0 else done * 100 / total}%",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { if (total == 0) 0f else done / total.toFloat() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    trackColor = MaterialTheme.colorScheme.surface,
                )
            }
        }
    }
}
