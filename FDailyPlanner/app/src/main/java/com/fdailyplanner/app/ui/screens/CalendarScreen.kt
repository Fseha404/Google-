package com.fdailyplanner.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fdailyplanner.app.FDailyPlannerApp
import com.fdailyplanner.app.data.isDoneOn
import com.fdailyplanner.app.ui.components.EmptyState
import com.fdailyplanner.app.ui.components.SectionHeader
import com.fdailyplanner.app.ui.components.TaskRow
import com.fdailyplanner.app.ui.components.TextInputDialog
import com.fdailyplanner.app.ui.components.taskComparator
import com.fdailyplanner.app.ui.formatDate
import com.fdailyplanner.app.ui.shortDow
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(outer: PaddingValues, openTask: (Long, LocalDate?) -> Unit) {
    val repo = FDailyPlannerApp.repo
    val data by repo.data.collectAsStateWithLifecycle()
    val today = LocalDate.now()
    var selectedEpoch by rememberSaveable { mutableLongStateOf(today.toEpochDay()) }
    val selected = LocalDate.ofEpochDay(selectedEpoch)
    var monthOffset by rememberSaveable { mutableLongStateOf(0L) }
    val month = YearMonth.from(today).plusMonths(monthOffset)
    var adding by remember { mutableStateOf(false) }

    val firstDow = data.settings.firstDayOfWeek
    val gridStart = month.atDay(1).with(TemporalAdjusters.previousOrSame(firstDow))
    val days = (0 until 42).map { gridStart.plusDays(it.toLong()) }
    val dayTasks = tasksOn(data, selected).sortedWith(taskComparator(selected))

    Scaffold(
        modifier = Modifier.padding(bottom = outer.calculateBottomPadding()),
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text(month.format(DateTimeFormatter.ofPattern("MMMM yyyy")), fontWeight = FontWeight.SemiBold) },
                actions = {
                    if (monthOffset != 0L || selected != today) {
                        TextButton(onClick = { monthOffset = 0; selectedEpoch = today.toEpochDay() }) { Text("Today") }
                    }
                    IconButton(onClick = { monthOffset-- }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Previous month") }
                    IconButton(onClick = { monthOffset++ }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next month") }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { adding = true }) { Icon(Icons.Filled.Add, "Add task") }
        },
    ) { inner ->
        LazyColumn(Modifier.fillMaxSize().padding(inner), contentPadding = PaddingValues(bottom = 96.dp)) {
            item {
                Column(Modifier.padding(horizontal = 8.dp)) {
                    Row(Modifier.fillMaxWidth()) {
                        for (i in 0 until 7) {
                            Text(
                                shortDow(firstDow.plus(i.toLong())),
                                Modifier.weight(1f).padding(vertical = 6.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                        }
                    }
                    days.chunked(7).forEach { week ->
                        Row(Modifier.fillMaxWidth()) {
                            week.forEach { d ->
                                val tasks = tasksOn(data, d)
                                val openCount = tasks.count { !it.isDoneOn(d) }
                                val inMonth = d.month == month.month
                                val isSel = d == selected
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .padding(2.dp)
                                        .clip(CircleShape)
                                        .background(if (isSel) MaterialTheme.colorScheme.primary else Color.Transparent)
                                        .then(
                                            if (d == today && !isSel) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                            else Modifier,
                                        )
                                        .clickable {
                                            selectedEpoch = d.toEpochDay()
                                            if (!inMonth) monthOffset += if (d < month.atDay(1)) -1 else 1
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            "${d.dayOfMonth}",
                                            color = when {
                                                isSel -> MaterialTheme.colorScheme.onPrimary
                                                !inMonth -> MaterialTheme.colorScheme.outline
                                                else -> MaterialTheme.colorScheme.onSurface
                                            },
                                            fontWeight = if (d == today) FontWeight.Bold else FontWeight.Normal,
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            val dots = minOf(tasks.size, 3)
                                            repeat(dots) { i ->
                                                Box(
                                                    Modifier
                                                        .size(4.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            (if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary)
                                                                .copy(alpha = if (i < openCount) 1f else 0.35f),
                                                        ),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item { SectionHeader(formatDate(selected, today) + if (dayTasks.isNotEmpty()) " (${dayTasks.size})" else "") }
            if (dayTasks.isEmpty()) {
                item { EmptyState(Icons.Outlined.EventAvailable, "No tasks", "Nothing scheduled for this day") }
            }
            items(dayTasks, key = { it.id }) { t ->
                TaskRow(t, selected, data, onToggle = { repo.toggleDone(t.id, selected) }, onClick = { openTask(t.id, selected) })
            }
        }
    }
    if (adding) {
        TextInputDialog(
            title = "New task · ${formatDate(selected, today)}",
            onDismiss = { adding = false },
            onConfirm = { adding = false; repo.addTask(it, date = selected) },
        )
    }
}
