package com.fdailyplanner.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fdailyplanner.app.FDailyPlannerApp
import com.fdailyplanner.app.data.Folder
import com.fdailyplanner.app.data.FolderColors
import com.fdailyplanner.app.data.PlannerData
import com.fdailyplanner.app.data.isDoneOn
import com.fdailyplanner.app.data.isRepeating
import com.fdailyplanner.app.ui.Routes
import com.fdailyplanner.app.ui.components.EmptyState
import com.fdailyplanner.app.ui.components.SectionHeader
import com.fdailyplanner.app.ui.components.TaskRow
import com.fdailyplanner.app.ui.components.TextInputDialog
import com.fdailyplanner.app.ui.components.taskComparator
import java.time.LocalDate

private fun openTaskCount(data: PlannerData, folderId: Long?): Int =
    data.tasks.count { it.parentId == null && it.folderId == folderId && (it.isRepeating() || !it.done) }

/**
 * [folderId] null = root list of folders; [Routes.INBOX_ID] = tasks without a folder; otherwise a folder.
 * [outer] is non-null when shown as a bottom-navigation tab.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderScreen(
    folderId: Long?,
    outer: PaddingValues?,
    openTask: (Long, LocalDate?) -> Unit,
    openFolder: (Long) -> Unit,
    onBack: (() -> Unit)?,
    onSearch: () -> Unit,
) {
    val repo = FDailyPlannerApp.repo
    val data by repo.data.collectAsStateWithLifecycle()
    val isRoot = folderId == null
    val isInbox = folderId == Routes.INBOX_ID
    val folder = folderId?.let { id -> data.folders.firstOrNull { it.id == id } }
    if (!isRoot && !isInbox && folder == null) {
        // Folder was deleted.
        androidx.compose.runtime.LaunchedEffect(Unit) { onBack?.invoke() }
        return
    }

    var newTask by remember { mutableStateOf(false) }
    var newFolder by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var fabOpen by remember { mutableStateOf(false) }

    val parentKey = if (isRoot || isInbox) null else folderId
    val subfolders = if (isInbox) emptyList() else data.folders.filter { it.parentId == parentKey }.sortedBy { it.order }
    val tasks = if (isRoot) emptyList() else data.tasks
        .filter { it.parentId == null && it.folderId == (if (isInbox) null else folderId) }
        .sortedWith(taskComparator(null))
    val openTasks = tasks.filterNot { t -> t.isDoneOn(if (t.isRepeating()) LocalDate.now() else null) }
    val doneTasks = tasks - openTasks.toSet()

    Scaffold(
        modifier = if (outer != null) Modifier.padding(bottom = outer.calculateBottomPadding()) else Modifier,
        contentWindowInsets = if (outer != null) WindowInsets(0) else androidx.compose.material3.ScaffoldDefaults.contentWindowInsets,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    if (onBack != null) IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                },
                title = {
                    Text(
                        when {
                            isRoot -> "Folders"
                            isInbox -> "Inbox"
                            else -> folder!!.name
                        },
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                actions = {
                    IconButton(onClick = onSearch) { Icon(Icons.Outlined.Search, "Search") }
                    if (folder != null) {
                        Box {
                            IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, "More") }
                            DropdownMenu(menu, onDismissRequest = { menu = false }) {
                                DropdownMenuItem(text = { Text("Rename / colour") }, onClick = { menu = false; renaming = true })
                                DropdownMenuItem(text = { Text("Delete folder") }, onClick = { menu = false; confirmDelete = true })
                            }
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (fabOpen && !isInbox && !isRoot) {
                    MiniFab("Folder", Icons.Outlined.CreateNewFolder) { fabOpen = false; newFolder = true }
                    MiniFab("Task", Icons.Outlined.PlaylistAdd) { fabOpen = false; newTask = true }
                }
                FloatingActionButton(onClick = {
                    when {
                        isRoot -> newFolder = true
                        isInbox -> newTask = true
                        else -> fabOpen = !fabOpen
                    }
                }) { Icon(Icons.Filled.Add, "Add") }
            }
        },
    ) { inner ->
        LazyColumn(Modifier.fillMaxSize().padding(inner), contentPadding = PaddingValues(bottom = 96.dp)) {
            if (isRoot) {
                item {
                    FolderRow(
                        name = "Inbox", color = MaterialTheme.colorScheme.primary,
                        icon = Icons.Outlined.Inbox, count = openTaskCount(data, null),
                    ) { openFolder(Routes.INBOX_ID) }
                }
            }
            if (subfolders.isNotEmpty()) {
                item { SectionHeader(if (isRoot) "My folders" else "Folders") }
                items(subfolders, key = { "f${it.id}" }) { f ->
                    val sub = data.folders.count { it.parentId == f.id }
                    FolderRow(f.name, Color(f.color), Icons.Outlined.Folder, openTaskCount(data, f.id),
                        subtitle = if (sub > 0) "$sub folder${if (sub > 1) "s" else ""}" else null) { openFolder(f.id) }
                }
            }
            if (isRoot && subfolders.isEmpty()) {
                item { EmptyState(Icons.Outlined.Folder, "No folders yet", "Group tasks into folders like Work, Home or Study") }
            }
            if (!isRoot) {
                if (openTasks.isNotEmpty()) item { SectionHeader("Tasks (${openTasks.size})") }
                items(openTasks, key = { "t${it.id}" }) { t ->
                    val occ = if (t.isRepeating()) LocalDate.now() else t.date
                    TaskRow(t, occ, data, onToggle = { repo.toggleDone(t.id, occ) },
                        onClick = { openTask(t.id, occ) }, showDate = true, showFolder = false)
                }
                if (doneTasks.isNotEmpty() && data.settings.showCompleted) {
                    item { SectionHeader("Completed (${doneTasks.size})") }
                    items(doneTasks, key = { "d${it.id}" }) { t ->
                        TaskRow(t, t.date, data, onToggle = { repo.toggleDone(t.id, t.date) },
                            onClick = { openTask(t.id, t.date) }, showDate = true, showFolder = false)
                    }
                }
                if (tasks.isEmpty() && subfolders.isEmpty()) {
                    item { EmptyState(Icons.Outlined.PlaylistAdd, "Empty", "Tap + to add tasks here") }
                }
            }
        }
    }

    if (newTask) {
        TextInputDialog(title = "New task", onDismiss = { newTask = false }) {
            newTask = false
            repo.addTask(it, folderId = if (isInbox) null else folderId)
        }
    }
    if (newFolder) {
        FolderDialog(null, onDismiss = { newFolder = false }) { name, color ->
            newFolder = false
            repo.addFolder(name, parentKey, color)
        }
    }
    if (renaming && folder != null) {
        FolderDialog(folder, onDismiss = { renaming = false }) { name, color ->
            renaming = false
            repo.updateFolder(folder.id) { it.copy(name = name, color = color) }
        }
    }
    if (confirmDelete && folder != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete \"${folder.name}\"?") },
            text = { Text("The folder, its subfolders and all tasks inside will be deleted.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onBack?.invoke(); repo.deleteFolder(folder.id) }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun MiniFab(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(shape = RoundedCornerShape(8.dp), tonalElevation = 3.dp, shadowElevation = 2.dp) {
            Text(label, Modifier.padding(horizontal = 10.dp, vertical = 4.dp), style = MaterialTheme.typography.labelLarge)
        }
        Spacer(Modifier.width(10.dp))
        SmallFloatingActionButton(onClick = onClick) { Icon(icon, label) }
    }
}

@Composable
private fun FolderRow(
    name: String,
    color: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    count: Int,
    subtitle: String? = null,
    onClick: () -> Unit,
) {
    Surface(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            Modifier
                .clickable(onClick = onClick)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(color.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) { Icon(icon, null, tint = color) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.bodyLarge)
                if (subtitle != null) {
                    Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (count > 0) Text("$count", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun FolderDialog(existing: Folder?, onDismiss: () -> Unit, onSave: (String, Long) -> Unit) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var color by remember { mutableStateOf(existing?.color ?: FolderColors[0]) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New folder" else "Edit folder") },
        text = {
            Column {
                OutlinedTextField(
                    name, { name = it }, label = { Text("Name") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(16.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FolderColors.forEach { c ->
                        Box(
                            Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(c))
                                .clickable { color = c },
                            contentAlignment = Alignment.Center,
                        ) { if (c == color) Icon(Icons.Filled.Check, null, tint = Color.White) }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name.trim(), color) }, enabled = name.isNotBlank()) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
