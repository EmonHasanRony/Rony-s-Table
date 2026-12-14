package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CustomSubject
import com.example.data.model.DailyTodo
import com.example.data.model.ProductivityAnalytics
import com.example.data.model.StudyDateUtils
import com.example.data.model.StudySession
import com.example.data.model.UiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StreakFlameColor

@Composable
fun FocusHomeScreen(
    notepadText: String,
    activeSubject: String,
    linkedTaskTitle: String,
    customSubjects: List<CustomSubject>,
    analytics: ProductivityAnalytics,
    todayTodosState: UiState<List<DailyTodo>>,
    sessionsState: UiState<List<StudySession>>,
    isSignedIn: Boolean,
    onOptionalSignInClick: () -> Unit,
    onNotepadChange: (String) -> Unit,
    onClearNotepad: () -> Unit,
    onSelectSubject: (String) -> Unit,
    onOpenAddSubjectDialog: () -> Unit,
    onClearLinkedTask: () -> Unit,
    onQuickAddTodo: (String) -> Unit,
    onOpenAddTodoDialog: () -> Unit,
    onToggleTodo: (DailyTodo) -> Unit,
    onFocusTodo: (DailyTodo) -> Unit,
    onEditTodo: (DailyTodo) -> Unit,
    onDeleteTodo: (DailyTodo) -> Unit,
    onEditSession: (StudySession) -> Unit,
    modifier: Modifier = Modifier
) {
    var quickTodoTitle by remember { mutableStateOf("") }
    var hideSyncBanner by remember { mutableStateOf(false) }
    val todayKey = remember { StudyDateUtils.todayDateKey() }
    val todaySessions = remember(sessionsState, todayKey) {
        (sessionsState as? UiState.Success)?.data?.filter { it.dateKey == todayKey } ?: emptyList()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Today Banner & Streak Pill
        item {
            TodayStreakStrip(
                analytics = analytics,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
            )
        }

        // Optional non-blocking Cloud Backup banner for guest users
        if (!isSignedIn && !hideSyncBanner) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Local Mode • Data saved on device",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Sign in with Google anytime to back up forever.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        TextButton(
                            onClick = onOptionalSignInClick,
                            modifier = Modifier.testTag("banner_sign_in_button")
                        ) {
                            Text("Sign in")
                        }
                        IconButton(
                            onClick = { hideSyncBanner = true },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Dismiss cloud backup reminder",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }

        // 2. Quick Study Notepad (placed where the timer used to be)
        item {
            QuickNotepadCard(
                notepadText = notepadText,
                activeSubject = activeSubject,
                linkedTaskTitle = linkedTaskTitle,
                customSubjects = customSubjects,
                onNotepadChange = onNotepadChange,
                onClearNotepad = onClearNotepad,
                onSelectSubject = onSelectSubject,
                onOpenAddSubjectDialog = onOpenAddSubjectDialog,
                onClearLinkedTask = onClearLinkedTask,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
            )
        }

        // 3. Today's To-Do List Header + Quick Add (First Layout Requirement)
        item {
            TodayTodoSectionHeader(
                todosState = todayTodosState,
                quickTodoTitle = quickTodoTitle,
                onQuickTodoTitleChange = { quickTodoTitle = it },
                onSubmitQuickTodo = {
                    val trimmed = quickTodoTitle.trim()
                    if (trimmed.isNotEmpty()) {
                        onQuickAddTodo(trimmed)
                        quickTodoTitle = ""
                    }
                },
                onOpenAddTodoDialog = onOpenAddTodoDialog,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
            )
        }

        // 4. Today's To-Do Items
        when (todayTodosState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
                    ) {
                        Text(
                            text = todayTodosState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
            is UiState.Success -> {
                val todos = todayTodosState.data
                if (todos.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 640.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.TaskAlt,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(30.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Plan today's focus tasks",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "Add a study task above and tap play on any task to link it to your stopwatch.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                } else {
                    items(todos, key = { it.id }) { todo ->
                        TodayTodoItemCard(
                            todo = todo,
                            isLinked = linkedTaskTitle == todo.title && todo.title.isNotBlank(),
                            onToggle = { onToggleTodo(todo) },
                            onFocus = { onFocusTodo(todo) },
                            onEdit = { onEditTodo(todo) },
                            onDelete = { onDeleteTodo(todo) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 640.dp)
                        )
                    }
                }
            }
        }

        // 5. Today's Logged Sessions (with direct Edit option for logged time)
        if (todaySessions.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Today's Study Log",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${StudyDateUtils.formatDurationMinutes(analytics.todayMinutes)} total",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            items(todaySessions, key = { it.id }) { session ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = session.subject,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val subtitle = buildString {
                                append(StudyDateUtils.formatTimestampTime(session.createdAt))
                                if (session.linkedTaskTitle.isNotBlank()) {
                                    append(" • ")
                                    append(session.linkedTaskTitle)
                                }
                            }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "${session.durationMinutes}m",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            IconButton(
                                onClick = { onEditSession(session) },
                                modifier = Modifier.testTag("home_edit_session_${session.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Edit logged session time",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun TodayStreakStrip(
    analytics: ProductivityAnalytics,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.weight(1f)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text(
                    text = StudyDateUtils.formatTodayBanner(),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${StudyDateUtils.formatDurationMinutes(analytics.todayMinutes)} / ${StudyDateUtils.formatDurationMinutes(analytics.dailyGoalMinutes)} goal",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.testTag("home_streak_badge")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.LocalFireDepartment,
                    contentDescription = "Study streak",
                    tint = StreakFlameColor,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = "${analytics.currentStreakDays}d",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "Streak",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickNotepadCard(
    notepadText: String,
    activeSubject: String,
    linkedTaskTitle: String,
    customSubjects: List<CustomSubject>,
    onNotepadChange: (String) -> Unit,
    onClearNotepad: () -> Unit,
    onSelectSubject: (String) -> Unit,
    onOpenAddSubjectDialog: () -> Unit,
    onClearLinkedTask: () -> Unit,
    modifier: Modifier = Modifier
) {
    val subjectNames = remember(customSubjects) {
        buildList {
            add("General")
            customSubjects.forEach { subj ->
                if (!subj.name.equals("General", ignoreCase = true)) {
                    add(subj.name)
                }
            }
        }
    }

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Custom Subject selector strip + (+) add custom subject button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                subjectNames.forEach { subj ->
                    FilterChip(
                        selected = activeSubject.equals(subj, ignoreCase = true),
                        onClick = { onSelectSubject(subj) },
                        label = { Text(subj, style = MaterialTheme.typography.labelMedium) }
                    )
                }
                AssistChip(
                    onClick = onOpenAddSubjectDialog,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "Add custom subject",
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("Subject", style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.testTag("home_add_subject_chip")
                )
            }

            AnimatedVisibility(visible = linkedTaskTitle.isNotBlank()) {
                AssistChip(
                    onClick = onClearLinkedTask,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Clear linked task",
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = "Task: $linkedTaskTitle",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }

            // Little Notepad Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EditNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Study Notepad",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${notepadText.length}/4000",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (notepadText.isNotEmpty()) {
                        IconButton(
                            onClick = onClearNotepad,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("notepad_clear_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteSweep,
                                contentDescription = "Clear notepad",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = notepadText,
                onValueChange = onNotepadChange,
                placeholder = {
                    Text("Jot down formulas, quick notes, or chapter ideas while studying...")
                },
                minLines = 4,
                maxLines = 8,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_notepad_input")
            )
        }
    }
}

@Composable
private fun TodayTodoSectionHeader(
    todosState: UiState<List<DailyTodo>>,
    quickTodoTitle: String,
    onQuickTodoTitleChange: (String) -> Unit,
    onSubmitQuickTodo: () -> Unit,
    onOpenAddTodoDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val todos = (todosState as? UiState.Success)?.data ?: emptyList()
    val doneCount = todos.count { it.completed }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Today's To-Do List",
                    style = MaterialTheme.typography.titleLarge
                )
                if (todos.isNotEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "$doneCount/${todos.size}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            TextButton(
                onClick = onOpenAddTodoDialog,
                modifier = Modifier.testTag("todo_open_dialog_button")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Detailed")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = quickTodoTitle,
                onValueChange = { onQuickTodoTitleChange(it.take(120)) },
                placeholder = { Text("Add a study task for today...") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onSubmitQuickTodo() }),
                modifier = Modifier
                    .weight(1f)
                    .testTag("quick_todo_input")
            )
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                IconButton(
                    onClick = onSubmitQuickTodo,
                    enabled = quickTodoTitle.trim().isNotEmpty(),
                    modifier = Modifier.testTag("quick_todo_add_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "Add task to today's list",
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun TodayTodoItemCard(
    todo: DailyTodo,
    isLinked: Boolean,
    onToggle: () -> Unit,
    onFocus: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isLinked) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = todo.completed,
                onCheckedChange = { onToggle() },
                modifier = Modifier.testTag("todo_checkbox_${todo.id}")
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp)
            ) {
                Text(
                    text = todo.title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.Medium,
                        textDecoration = if (todo.completed) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (todo.completed) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val metaParts = buildList {
                    if (todo.subject.isNotBlank()) add(todo.subject)
                    if (todo.targetMinutes > 0L) add("${todo.targetMinutes}m target")
                }
                if (metaParts.isNotEmpty()) {
                    Text(
                        text = metaParts.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!todo.completed) {
                IconButton(
                    onClick = onFocus,
                    modifier = Modifier.testTag("todo_focus_${todo.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PlayCircleOutline,
                        contentDescription = "Focus stopwatch on this task",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("todo_edit_${todo.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "Edit task",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("todo_delete_${todo.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete task",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
