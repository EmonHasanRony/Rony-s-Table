package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.DailyTodo
import com.example.data.model.StudyDateUtils
import com.example.data.model.StudySession
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ThemePreference

@Composable
fun EditStopwatchTimeDialog(
    currentMinutes: Int,
    onDismiss: () -> Unit,
    onApplyMinutes: (Int) -> Unit,
    onSaveSessionWithMinutes: (Int) -> Unit
) {
    var minutesText by remember { mutableStateOf(currentMinutes.coerceAtLeast(0).toString()) }
    val parsedMinutes = minutesText.toIntOrNull()?.coerceIn(0, 720)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Stopwatch Time", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "Modify the stopwatch elapsed minutes or log the edited duration directly.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            val next = ((parsedMinutes ?: currentMinutes) - 5).coerceIn(0, 720)
                            minutesText = next.toString()
                        },
                        modifier = Modifier.testTag("stopwatch_edit_minus5")
                    ) {
                        Icon(Icons.Outlined.Remove, contentDescription = "Decrease 5 minutes")
                    }
                    Text(
                        text = "${parsedMinutes ?: currentMinutes} min",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    IconButton(
                        onClick = {
                            val next = ((parsedMinutes ?: currentMinutes) + 5).coerceIn(0, 720)
                            minutesText = next.toString()
                        },
                        modifier = Modifier.testTag("stopwatch_edit_plus5")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "Increase 5 minutes")
                    }
                }

                OutlinedTextField(
                    value = minutesText,
                    onValueChange = { raw ->
                        minutesText = raw.filter { it.isDigit() }.take(3)
                    },
                    label = { Text("Minutes (0–720)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stopwatch_edit_minutes_input")
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onApplyMinutes(parsedMinutes ?: currentMinutes) },
                    enabled = parsedMinutes != null
                ) {
                    Text("Set")
                }
                Button(
                    onClick = { onSaveSessionWithMinutes((parsedMinutes ?: currentMinutes).coerceAtLeast(1)) },
                    enabled = (parsedMinutes ?: 0) >= 1,
                    modifier = Modifier.testTag("stopwatch_edit_log_button")
                ) {
                    Text("Log Session")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditOrAddSessionDialog(
    existingSession: StudySession?,
    customSubjectNames: List<String>,
    defaultSubject: String = "General",
    onDismiss: () -> Unit,
    onSave: (subject: String, note: String, durationMinutes: Long, dateKey: String) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var subject by remember { mutableStateOf(existingSession?.subject ?: defaultSubject) }
    var note by remember { mutableStateOf(existingSession?.note ?: "") }
    var minutesText by remember { mutableStateOf((existingSession?.durationMinutes ?: 25L).toString()) }
    var dateKey by remember {
        mutableStateOf(
            existingSession?.dateKey?.ifBlank { StudyDateUtils.todayDateKey() }
                ?: StudyDateUtils.todayDateKey()
        )
    }

    val parsedMinutes = minutesText.toLongOrNull()?.coerceIn(1L, 720L)
    val isDateValid = dateKey.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existingSession == null) "Log Study Session" else "Edit Study Session",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = minutesText,
                    onValueChange = { minutesText = it.filter { ch -> ch.isDigit() }.take(3) },
                    label = { Text("Study Time (minutes, 1–720)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("session_edit_minutes_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(-15, -5, 5, 15).forEach { delta ->
                        OutlinedButton(
                            onClick = {
                                val curr = parsedMinutes ?: 25L
                                minutesText = (curr + delta).coerceIn(1L, 720L).toString()
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = if (delta > 0) "+$delta" else "$delta",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it.take(60) },
                    label = { Text("Custom Subject") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("session_edit_subject_input")
                )

                if (customSubjectNames.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        customSubjectNames.forEach { chip ->
                            FilterChip(
                                selected = subject.equals(chip, ignoreCase = true),
                                onClick = { subject = chip },
                                label = { Text(chip, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = dateKey,
                    onValueChange = { dateKey = it.take(10) },
                    label = { Text("Date (YYYY-MM-DD, auto-dated)") },
                    singleLine = true,
                    isError = !isDateValid,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("session_edit_date_input")
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(300) },
                    label = { Text("Session Note (optional)") },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("session_edit_note_input")
                )

                if (existingSession != null && onDelete != null) {
                    TextButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.testTag("session_delete_button")
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Delete Session")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        subject.trim().ifBlank { "General" },
                        note.trim(),
                        parsedMinutes ?: 25L,
                        dateKey
                    )
                },
                enabled = parsedMinutes != null && parsedMinutes >= 1L && isDateValid,
                modifier = Modifier.testTag("session_edit_save_button")
            ) {
                Text(if (existingSession == null) "Log Session" else "Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddOrEditTodoDialog(
    existingTodo: DailyTodo?,
    customSubjectNames: List<String>,
    onDismiss: () -> Unit,
    onSave: (title: String, subject: String, targetMinutes: Long) -> Unit
) {
    var title by remember { mutableStateOf(existingTodo?.title ?: "") }
    var subject by remember { mutableStateOf(existingTodo?.subject ?: "") }
    var targetMinutesText by remember { mutableStateOf((existingTodo?.targetMinutes ?: 0L).toString()) }

    val parsedTarget = targetMinutesText.toLongOrNull()?.coerceIn(0L, 720L) ?: 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existingTodo == null) "Add Today's Task" else "Edit Task",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(120) },
                    label = { Text("What do you want to study today?") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("todo_title_input")
                )
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it.take(60) },
                    label = { Text("Subject tag (optional)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("todo_subject_input")
                )
                if (customSubjectNames.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        customSubjectNames.forEach { name ->
                            FilterChip(
                                selected = subject.equals(name, ignoreCase = true),
                                onClick = { subject = name },
                                label = { Text(name, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = targetMinutesText,
                    onValueChange = { targetMinutesText = it.filter { c -> c.isDigit() }.take(3) },
                    label = { Text("Estimated minutes (optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("todo_minutes_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title.trim(), subject.trim(), parsedTarget) },
                enabled = title.trim().isNotEmpty(),
                modifier = Modifier.testTag("todo_save_button")
            ) {
                Text(if (existingTodo == null) "Add Task" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AddOrEditNameDialog(
    title: String,
    fieldLabel: String,
    initialValue: String = "",
    confirmLabel: String = "Save",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember { mutableStateOf(initialValue) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.headlineSmall) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(120) },
                label = { Text(fieldLabel) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("name_dialog_input")
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(text.trim()) },
                enabled = text.trim().isNotEmpty(),
                modifier = Modifier.testTag("name_dialog_confirm")
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun SettingsAndAccountDialog(
    userEmail: String?,
    currentDailyGoalMinutes: Long,
    currentTheme: ThemePreference,
    isSigningIn: Boolean,
    authErrorMessage: String?,
    onThemeSelected: (ThemePreference) -> Unit,
    onSaveDailyGoal: (Long) -> Unit,
    onSignInWithGoogle: () -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    var goalText by remember { mutableStateOf(currentDailyGoalMinutes.toString()) }
    val parsedGoal = goalText.toLongOrNull()?.coerceIn(10L, 720L)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Preferences & Cloud Backup", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Appearance", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemePreference.entries.forEach { option ->
                        FilterChip(
                            selected = currentTheme == option,
                            onClick = { onThemeSelected(option) },
                            label = { Text(option.label) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                HorizontalDivider()

                Text("Daily Study Goal (minutes)", style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(
                    value = goalText,
                    onValueChange = { goalText = it.filter { c -> c.isDigit() }.take(3) },
                    label = { Text("Minutes per day (10–720)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("daily_goal_input")
                )

                HorizontalDivider()

                Text("Cloud Sync (Optional)", style = MaterialTheme.typography.titleSmall)
                if (userEmail.isNullOrBlank()) {
                    Text(
                        text = "Currently saving locally on this device. Sign in with Google to save your study history, subjects, streaks, and tasks forever across devices.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!authErrorMessage.isNullOrBlank()) {
                        Text(
                            text = authErrorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Button(
                        onClick = onSignInWithGoogle,
                        enabled = !isSigningIn,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_google_sign_in_button")
                    ) {
                        Text(if (isSigningIn) "Signing in..." else "Sign in with Google")
                    }
                } else {
                    Text(
                        text = "Backed up forever to $userEmail",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedButton(
                        onClick = onSignOut,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Sign out (switch to local)")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    parsedGoal?.let { onSaveDailyGoal(it) }
                    onDismiss()
                },
                enabled = parsedGoal != null,
                modifier = Modifier.testTag("save_preferences_button")
            ) {
                Text("Done")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
