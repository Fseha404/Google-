package com.fdailyplanner.app.ui.screens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fdailyplanner.app.FDailyPlannerApp
import com.fdailyplanner.app.data.isRepeating
import com.fdailyplanner.app.ui.components.EmptyState
import com.fdailyplanner.app.ui.components.TaskRow
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(openTask: (Long, LocalDate?) -> Unit, onBack: () -> Unit) {
    val repo = FDailyPlannerApp.repo
    val data by repo.data.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    val q = query.trim()
    val results = if (q.isEmpty()) emptyList() else data.tasks.filter {
        it.title.contains(q, ignoreCase = true) || it.note.contains(q, ignoreCase = true)
    }.sortedWith(compareBy({ it.done }, { it.date ?: LocalDate.MAX }))

    Scaffold(topBar = {
        TopAppBar(
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
            title = {
                TextField(
                    query, { query = it },
                    placeholder = { Text("Search tasks and notes") },
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                    ),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                )
            },
        )
    }) { inner ->
        LazyColumn(Modifier.fillMaxSize().padding(inner), contentPadding = PaddingValues(bottom = 24.dp)) {
            if (q.isNotEmpty() && results.isEmpty()) {
                item { EmptyState(Icons.Outlined.SearchOff, "No results", "Nothing matches \"$q\"") }
            }
            items(results, key = { it.id }) { t ->
                val occ = if (t.isRepeating()) LocalDate.now() else t.date
                TaskRow(t, occ, data, onToggle = { repo.toggleDone(t.id, occ) }, onClick = { openTask(t.id, occ) }, showDate = true)
            }
        }
    }
}
