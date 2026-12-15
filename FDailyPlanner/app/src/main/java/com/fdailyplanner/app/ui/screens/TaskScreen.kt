package com.fdailyplanner.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fdailyplanner.app.FDailyPlannerApp
import com.fdailyplanner.app.data.PlannerData
import com.fdailyplanner.app.data.Priority
import com.fdailyplanner.app.data.RepeatType
import com.fdailyplanner.app.data.Task
import com.fdailyplanner.app.data.isDoneOn
import com.fdailyplanner.app.data.isRepeating
import com.fdailyplanner.app.data.repeatLabel
import com.fdailyplanner.app.ui.components.PickDateDialog
import com.fdailyplanner.app.ui.components.PickTimeDialog
import com.fdailyplanner.app.ui.components.priorityColor
import com.fdailyplanner.app.ui.components.subtaskProgress
import com.fdailyplanner.app.ui.formatDate
import com.fdailyplanner.app.ui.formatTime
import com.fdailyplanner.app.ui.shortDow
import java.time.DayOfWeek
import java.time.LocalDate

private val reminderOffsets = listOf(0 to "At time of task", 5 to "5 minutes before", 15 to "15 minutes before",
    30 to "30 minutes before", 60 to "1 hour before", 1440 to "1 day before")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskScreen(
    taskId: Long,
    occurrence: LocalDate?,
    openTask: (Long, LocalDate?) -> Unit,
    onBack: () -> Unit,
) {
    val repo = FDailyPlannerApp.repo
    val data by repo.data.collectAsStateWithLifecycle()
    val task = data.tasks.firstOrNull { it.id == taskId }
    if (task == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    val occ = if (task.isRepeating()) occurrence ?: LocalDate.now() else null
    val isSub = task.parentId != null
    val is24 = data.settings.is24Hour

    var title by remember(taskId) { mutableStateOf(task.title) }
    var note by remember(taskId) { mutableStateOf(task.note) }
    var newSub by remember(taskId) { mutableStateOf("") }
    var menu by remember { mutableStateOf(false) }
    var pickDate by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf(false) }
    var pickRepeat by remember { mutableStateOf(false) }
    var pickFolder by remember { mutableStateOf(false) }
    var pickOffset by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val update: ((Task) -> Task) -> Unit = { repo.updateTask(taskId, it) }
    val subtasks = repo.children(taskId, data)
    val (subDone, subTotal) = subtaskProgress(task, data)

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                title = {
                    Text(
                        if (isSub) "Subtask" else if (occ != null) formatDate(occ) else "Task",
                        style = MaterialTheme.typography.titleMedium,
                    )
                },
                actions = {
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, "More") }
                        DropdownMenu(menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(
                                text = { Text("Duplicate") }, leadingIcon = { Icon(Icons.Outlined.ContentCopy, null) },
                                onClick = { menu = false; repo.duplicateTask(taskId) },
                            )
                            DropdownMenuItem(
                                text = { Text("Delete") }, leadingIcon = { Icon(Icons.Outlined.Delete, null) },
                                onClick = { menu = false; confirmDelete = true },
                            )
                        }
                    }
                },
            )
        },
    ) { inner ->
        LazyColumn(
            Modifier
                .fillMaxSize()
                .padding(inner)
                .imePadding(),
            contentPadding = PaddingValues(bottom = 32.dp),
        ) {
            // Breadcrumb to parent tasks
            if (isSub) {
                item { Breadcrumb(task, data) { openTask(it, occurrence) } }
            }
            item {
                Row(Modifier.padding(start = 8.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = task.isDoneOn(occ), onCheckedChange = { repo.toggleDone(taskId, occ) })
                    TextField(
                        value = title,
                        onValueChange = { title = it; update { t -> t.copy(title = it) } },
                        placeholder = { Text("Task title") },
                        textStyle = TextStyle(
                            fontSize = 22.sp, fontWeight = FontWeight.SemiBold,
                            textDecoration = if (task.isDoneOn(occ)) TextDecoration.LineThrough else null,
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        colors = clearFieldColors(),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            item {
                TextField(
                    value = note,
                    onValueChange = { note = it; update { t -> t.copy(note = it) } },
                    placeholder = { Text("Add note") },
                    colors = clearFieldColors(),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 48.dp, end = 16.dp),
                )
            }
            item { HorizontalDivider(Modifier.padding(vertical = 8.dp)) }

            if (!isSub) {
                item {
                    Prop(Icons.Outlined.CalendarToday, "Date", task.date?.let { formatDate(it) } ?: "No date",
                        onClear = if (task.date != null) ({
                            update { it.copy(date = null, time = null, reminder = false, repeat = RepeatType.NONE) }
                        }) else null) { pickDate = true }
                }
                item {
                    Prop(Icons.Outlined.Schedule, "Time", task.time?.let { formatTime(it, is24) } ?: "No time",
                        enabled = task.date != null,
                        onClear = if (task.time != null) ({ update { it.copy(time = null, reminder = false) } }) else null) {
                        pickTime = true
                    }
                }
                item {
                    ListItem(
                        leadingContent = { Icon(Icons.Outlined.NotificationsNone, null) },
                        headlineContent = { Text("Reminder") },
                        supportingContent = {
                            Text(
                                when {
                                    task.time == null -> "Set a time to enable reminders"
                                    task.reminder -> reminderOffsets.firstOrNull { it.first == task.reminderOffset }?.second ?: "On"
                                    else -> "Off"
                                },
                            )
                        },
                        trailingContent = {
                            Switch(
                                checked = task.reminder, enabled = task.time != null,
                                onCheckedChange = { on -> update { it.copy(reminder = on) } },
                            )
                        },
                        modifier = Modifier.clickable(enabled = task.reminder) { pickOffset = true },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    )
                }
                item {
                    Prop(Icons.Outlined.Repeat, "Repeat", repeatLabel(task), enabled = task.date != null) { pickRepeat = true }
                }
                item {
                    val folder = task.folderId?.let { id -> data.folders.firstOrNull { it.id == id } }
                    Prop(
                        if (folder != null) Icons.Outlined.Folder else Icons.Outlined.Inbox, "Folder",
                        folder?.name ?: "Inbox", iconTint = folder?.let { Color(it.color) },
                    ) { pickFolder = true }
                }
            }
            item { PriorityRow(task.priority) { p -> update { it.copy(priority = p) } } }
            item { HorizontalDivider(Modifier.padding(vertical = 8.dp)) }

            // Subtasks
            item {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Subtasks", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f))
                        if (subTotal > 0) Text("$subDone/$subTotal · ${subDone * 100 / subTotal}%",
                            style = MaterialTheme.typography.labelMedium)
                    }
                    if (subTotal > 0) {
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { subDone / subTotal.toFloat() },
                            modifier = Modifier.fillMaxWidth().height(6.dp),
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        )
                    }
                }
            }
            items(subtasks, key = { it.id }) { s ->
                SubtaskRow(s, data,
                    onToggle = { repo.toggleDone(s.id, null) },
                    onOpen = { openTask(s.id, occurrence) },
                    onUp = { repo.moveTask(s.id, true) },
                    onDown = { repo.moveTask(s.id, false) },
                    onDelete = { repo.deleteTask(s.id) })
            }
            item {
                val add = {
                    if (newSub.isNotBlank()) {
                        repo.addTask(newSub, parentId = taskId)
                        newSub = ""
                    }
                }
                Row(Modifier.padding(start = 8.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = add) { Icon(Icons.Filled.Add, "Add subtask", tint = MaterialTheme.colorScheme.primary) }
                    TextField(
                        value = newSub,
                        onValueChange = { newSub = it },
                        placeholder = { Text("Add subtask") },
                        singleLine = true,
                        colors = clearFieldColors(),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { add() }),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    if (pickDate) PickDateDialog(task.date, onDismiss = { pickDate = false }) { d ->
        pickDate = false; update { it.copy(date = d) }
    }
    if (pickTime) PickTimeDialog(task.time, is24, onDismiss = { pickTime = false }) { t ->
        pickTime = false; update { it.copy(time = t) }
    }
    if (pickOffset) {
        AlertDialog(
            onDismissRequest = { pickOffset = false },
            title = { Text("Remind me") },
            text = {
                Column {
                    reminderOffsets.forEach { (min, label) ->
                        RadioLine(label, task.reminderOffset == min) { pickOffset = false; update { it.copy(reminderOffset = min) } }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { pickOffset = false }) { Text("Close") } },
        )
    }
    if (pickRepeat) RepeatDialog(task, onDismiss = { pickRepeat = false }) { changed ->
        pickRepeat = false; update { changed }
    }
    if (pickFolder) {
        AlertDialog(
            onDismissRequest = { pickFolder = false },
            title = { Text("Move to folder") },
            text = {
                LazyColumn {
                    item { RadioLine("Inbox", task.folderId == null) { pickFolder = false; update { it.copy(folderId = null) } } }
                    items(folderTree(data)) { (f, depth) ->
                        RadioLine("    ".repeat(depth) + f.name, task.folderId == f.id) {
                            pickFolder = false; update { it.copy(folderId = f.id) }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { pickFolder = false }) { Text("Close") } },
        )
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete task?") },
            text = {
                Text(
                    if (task.isRepeating()) "All occurrences of this repeating task and its subtasks will be deleted."
                    else "This task and all its subtasks will be deleted.",
                )
            },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onBack(); repo.deleteTask(taskId) }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}

private fun folderTree(data: PlannerData): List<Pair<com.fdailyplanner.app.data.Folder, Int>> {
    val out = mutableListOf<Pair<com.fdailyplanner.app.data.Folder, Int>>()
    fun walk(parent: Long?, depth: Int) {
        data.folders.filter { it.parentId == parent }.sortedBy { it.order }.forEach {
            out += it to depth
            walk(it.id, depth + 1)
        }
    }
    walk(null, 0)
    return out
}

@Composable
private fun clearFieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
    focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
)

@Composable
private fun Breadcrumb(task: Task, data: PlannerData, open: (Long) -> Unit) {
    val chain = generateSequence(task.parentId?.let { p -> data.tasks.firstOrNull { it.id == p } }) { t ->
        t.parentId?.let { p -> data.tasks.firstOrNull { it.id == p } }
    }.toList().reversed()
    Row(
        Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        chain.forEachIndexed { i, t ->
            if (i > 0) Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(16.dp))
            Text(
                t.title.ifBlank { "Untitled" },
                Modifier.clickable { open(t.id) }.padding(4.dp),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun Prop(
    icon: ImageVector,
    label: String,
    value: String,
    enabled: Boolean = true,
    iconTint: Color? = null,
    onClear: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    ListItem(
        leadingContent = { Icon(icon, null, tint = iconTint ?: MaterialTheme.colorScheme.onSurfaceVariant) },
        headlineContent = { Text(label) },
        supportingContent = { Text(value) },
        trailingContent = onClear?.let { { IconButton(onClick = it) { Icon(Icons.Filled.Close, "Clear $label") } } },
        modifier = Modifier.clickable(enabled = enabled, onClick = onClick),
        colors = ListItemDefaults.colors(
            containerColor = Color.Transparent,
            headlineColor = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
            supportingColor = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.outline,
        ),
    )
}

@Composable
private fun PriorityRow(current: Priority, onChange: (Priority) -> Unit) {
    Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.Flag, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Priority.entries.forEach { p ->
                FilterChip(
                    selected = current == p,
                    onClick = { onChange(p) },
                    label = { Text(p.name.lowercase().replaceFirstChar(Char::uppercase).let { if (p == Priority.NONE) "None" else it }) },
                    leadingIcon = priorityColor(p)?.let { c -> { Icon(Icons.Outlined.Flag, null, tint = c, modifier = Modifier.size(16.dp)) } },
                )
            }
        }
    }
}

@Composable
private fun SubtaskRow(
    s: Task,
    data: PlannerData,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
    onUp: () -> Unit,
    onDown: () -> Unit,
    onDelete: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    val (d, t) = subtaskProgress(s, data)
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(start = 8.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(s.done, onCheckedChange = { onToggle() })
        Column(Modifier.weight(1f)) {
            Text(
                s.title.ifBlank { "Untitled" },
                textDecoration = if (s.done) TextDecoration.LineThrough else null,
                color = if (s.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            )
            if (t > 0 || s.note.isNotBlank()) {
                Text(
                    listOfNotNull(if (t > 0) "$d/$t subtasks" else null, s.note.lineSequence().firstOrNull()?.takeIf { it.isNotBlank() })
                        .joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
        priorityColor(s.priority)?.let { Icon(Icons.Outlined.Flag, null, Modifier.size(16.dp), tint = it) }
        Box {
            IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, "Subtask options") }
            DropdownMenu(menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = { Text("Move up") }, onClick = { menu = false; onUp() })
                DropdownMenuItem(text = { Text("Move down") }, onClick = { menu = false; onDown() })
                DropdownMenuItem(text = { Text("Delete") }, onClick = { menu = false; onDelete() })
            }
        }
    }
}

@Composable
private fun RadioLine(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .selectable(selected, onClick = onClick)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected, onClick = onClick)
        Text(label)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RepeatDialog(task: Task, onDismiss: () -> Unit, onSave: (Task) -> Unit) {
    var type by remember { mutableStateOf(task.repeat) }
    var interval by remember { mutableIntStateOf(task.repeatInterval.coerceAtLeast(1)) }
    var days by remember { mutableStateOf(task.repeatDays.ifEmpty { setOfNotNull(task.date?.dayOfWeek) }) }
    var end by remember { mutableStateOf(task.repeatEnd) }
    var pickEnd by remember { mutableStateOf(false) }
    val unit = when (type) {
        RepeatType.DAILY -> "day(s)"; RepeatType.WEEKLY -> "week(s)"
        RepeatType.MONTHLY -> "month(s)"; RepeatType.YEARLY -> "year(s)"; RepeatType.NONE -> ""
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Repeat") },
        text = {
            Column {
                listOf(
                    RepeatType.NONE to "Does not repeat", RepeatType.DAILY to "Daily", RepeatType.WEEKLY to "Weekly",
                    RepeatType.MONTHLY to "Monthly", RepeatType.YEARLY to "Yearly",
                ).forEach { (t, l) -> RadioLine(l, type == t) { type = t } }
                if (type != RepeatType.NONE) {
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Every")
                        Spacer(Modifier.width(8.dp))
                        OutlinedTextField(
                            value = interval.toString(),
                            onValueChange = { v -> v.filter(Char::isDigit).take(3).toIntOrNull()?.let { interval = it.coerceAtLeast(1) } },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                            modifier = Modifier.width(72.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(unit)
                    }
                }
                if (type == RepeatType.WEEKLY) {
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        DayOfWeek.entries.forEach { d ->
                            FilterChip(
                                selected = d in days,
                                onClick = { days = if (d in days && days.size > 1) days - d else days + d },
                                label = { Text(shortDow(d)) },
                            )
                        }
                    }
                }
                if (type != RepeatType.NONE) {
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { pickEnd = true }) { Text(end?.let { "Ends ${formatDate(it)}" } ?: "Ends: never") }
                        if (end != null) IconButton(onClick = { end = null }) { Icon(Icons.Filled.Close, "No end date") }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(task.copy(repeat = type, repeatInterval = interval,
                    repeatDays = if (type == RepeatType.WEEKLY) days else emptySet(),
                    repeatEnd = if (type == RepeatType.NONE) null else end))
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
    if (pickEnd) PickDateDialog(end ?: task.date, onDismiss = { pickEnd = false }) { pickEnd = false; end = it }
}
