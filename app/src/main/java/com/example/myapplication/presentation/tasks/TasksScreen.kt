package com.example.myapplication.presentation.tasks

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.R
import com.example.myapplication.domain.model.FocusTask
import com.example.myapplication.domain.model.SortOrder
import com.example.myapplication.domain.model.TaskStats
import com.example.myapplication.presentation.components.ContentStateLayout
import com.example.myapplication.presentation.components.FocusScaffold
import com.example.myapplication.presentation.components.MessageEffect
import com.example.myapplication.presentation.components.MessageView
import com.example.myapplication.presentation.components.OfflineBanner
import com.example.myapplication.presentation.components.SnackbarController
import com.example.myapplication.presentation.theme.Spacing
import org.koin.androidx.compose.koinViewModel

/** The last card must not be covered by the floating button. */
private val ListBottomPadding = 88.dp

@Composable
fun TasksRoute(
    snackbar: SnackbarController,
    onOpenTask: (String) -> Unit,
    onStartTimer: (String) -> Unit,
    onAddTask: () -> Unit,
    viewModel: TasksViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    MessageEffect(state.messageRes, snackbar, viewModel::onMessageShown)
    FocusScaffold(
        title = stringResource(R.string.app_name),
        snackbar = snackbar,
        actions = { SortMenu(state.sortOrder, viewModel::onSortOrderChange) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddTask) {
                Icon(painterResource(R.drawable.ic_add), stringResource(R.string.action_add_task))
            }
        },
    ) {
        ContentStateLayout(
            state = state.content,
            onRetry = viewModel::onRetry,
            empty = {
                MessageView(
                    iconRes = R.drawable.ic_checklist,
                    title = stringResource(R.string.tasks_empty_title),
                    text = stringResource(R.string.tasks_empty_text),
                    actionText = stringResource(R.string.action_add_task),
                    onAction = onAddTask,
                )
            },
        ) { content ->
            Column(Modifier.fillMaxSize()) {
                OfflineBanner(content.isOffline, viewModel::onRetry)
                TaskList(
                    content = content,
                    filter = state.filter,
                    onFilterChange = viewModel::onFilterChange,
                    onOpenTask = onOpenTask,
                    onToggle = viewModel::onToggle,
                    onStartTimer = onStartTimer,
                )
            }
        }
    }
}

@Composable
private fun TaskList(
    content: TasksContent,
    filter: TaskFilter,
    onFilterChange: (TaskFilter) -> Unit,
    onOpenTask: (String) -> Unit,
    onToggle: (FocusTask) -> Unit,
    onStartTimer: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = Spacing.m,
            top = Spacing.s,
            end = Spacing.m,
            bottom = ListBottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        item(key = "stats") { StatsCard(content.stats) }
        item(key = "filters") { FilterRow(filter, onFilterChange) }
        if (content.tasks.isEmpty()) {
            item(key = "nothing_found") {
                Text(
                    text = stringResource(R.string.tasks_filter_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(Spacing.m),
                )
            }
        }
        items(content.tasks, key = { it.id }) { task ->
            TaskCard(
                task = task,
                onOpen = { onOpenTask(task.id) },
                onToggle = { onToggle(task) },
                onStart = { onStartTimer(task.id) },
                modifier = Modifier.animateItem(),
            )
        }
    }
}

@Composable
private fun StatsCard(stats: TaskStats) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Row(Modifier.fillMaxWidth().padding(Spacing.m), horizontalArrangement = Arrangement.SpaceBetween) {
            StatItem(stats.focusMinutes, R.string.stats_minutes)
            StatItem(stats.completed, R.string.stats_completed)
            StatItem(stats.remaining, R.string.stats_remaining)
        }
    }
}

@Composable
private fun StatItem(value: Int, @StringRes labelRes: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value.toString(), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(labelRes), style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun FilterRow(selected: TaskFilter, onSelect: (TaskFilter) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        items(TaskFilter.entries, key = { it.name }) { filter ->
            FilterChip(
                selected = filter == selected,
                onClick = { onSelect(filter) },
                label = { Text(stringResource(filter.labelRes)) },
            )
        }
    }
}

@Composable
private fun TaskCard(
    task: FocusTask,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    onStart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val toggleDescription = stringResource(R.string.tasks_toggle_description, task.title)
    Card(onClick = onOpen, modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(Spacing.s),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = task.isCompleted,
                onCheckedChange = { onToggle() },
                modifier = Modifier.semantics { contentDescription = toggleDescription },
            )
            Column(Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.minutes_format, task.plannedMinutes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!task.isCompleted) {
                IconButton(onClick = onStart) {
                    Icon(
                        painter = painterResource(R.drawable.ic_play),
                        contentDescription = stringResource(R.string.tasks_start_description, task.title),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun SortMenu(selected: SortOrder, onSelect: (SortOrder) -> Unit) {
    var isExpanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { isExpanded = true }) {
            Icon(painterResource(R.drawable.ic_sort), stringResource(R.string.action_sort))
        }
        DropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            SortOrder.entries.forEach { order ->
                DropdownMenuItem(
                    text = { Text(stringResource(order.labelRes)) },
                    leadingIcon = { RadioButton(selected = order == selected, onClick = null) },
                    onClick = {
                        isExpanded = false
                        onSelect(order)
                    },
                )
            }
        }
    }
}

private val TaskFilter.labelRes: Int
    @StringRes get() = when (this) {
        TaskFilter.ALL -> R.string.filter_all
        TaskFilter.TODO -> R.string.filter_todo
        TaskFilter.DONE -> R.string.filter_done
    }

private val SortOrder.labelRes: Int
    @StringRes get() = when (this) {
        SortOrder.NEWEST -> R.string.sort_newest
        SortOrder.TITLE -> R.string.sort_title
        SortOrder.DURATION -> R.string.sort_duration
    }
