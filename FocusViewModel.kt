package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.LocalFocusRepository
import com.example.data.model.CustomSubject
import com.example.data.model.DailyTodo
import com.example.data.model.ProductivityAnalytics
import com.example.data.model.StudyChapter
import com.example.data.model.StudyDateUtils
import com.example.data.model.StudySession
import com.example.data.model.SyllabusSummary
import com.example.data.model.UiState
import com.example.data.model.UserSettings
import com.example.data.preferences.ThemePreferencesRepository
import com.example.data.remote.FocusRepository
import com.example.ui.theme.ThemePreference
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StopwatchUiState(
    val elapsedSeconds: Int = 0,
    val isRunning: Boolean = false,
    val hasStarted: Boolean = false,
    val selectedSubject: String = "General",
    val linkedTaskTitle: String = ""
) {
    val elapsedMinutesRounded: Long
        get() = ((elapsedSeconds + 30) / 60).coerceAtLeast(1).toLong()
}

class FocusViewModel(
    private val cloudRepository: FocusRepository,
    private val localRepository: LocalFocusRepository,
    private val prefsRepository: ThemePreferencesRepository,
    private val currentUserId: String?
) : ViewModel() {

    private val _stopwatchState = MutableStateFlow(StopwatchUiState())
    val stopwatchState: StateFlow<StopwatchUiState> = _stopwatchState.asStateFlow()

    private val _notepadDraft = MutableStateFlow("")
    val notepadDraft: StateFlow<String> = _notepadDraft.asStateFlow()

    private val _feedbackMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val feedbackMessages = _feedbackMessages.asSharedFlow()

    private var tickerJob: Job? = null
    private var notepadSaveJob: Job? = null
    private var hasLocalNotepadEdits = false
    private var accumulatedStopwatchSeconds = 0
    private var stopwatchRunStartMillis: Long? = null

    val sessionsState: StateFlow<UiState<List<StudySession>>> = (
        if (!currentUserId.isNullOrBlank()) {
            cloudRepository.observeStudySessions(currentUserId)
        } else {
            localRepository.observeStudySessions()
        }
    )
        .map<List<StudySession>, UiState<List<StudySession>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing study sessions", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load study sessions"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val todosState: StateFlow<UiState<List<DailyTodo>>> = (
        if (!currentUserId.isNullOrBlank()) {
            cloudRepository.observeDailyTodos(currentUserId)
        } else {
            localRepository.observeDailyTodos()
        }
    )
        .map<List<DailyTodo>, UiState<List<DailyTodo>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing daily todos", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load today's to-do list"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val subjectsState: StateFlow<UiState<List<CustomSubject>>> = (
        if (!currentUserId.isNullOrBlank()) {
            cloudRepository.observeSubjects(currentUserId)
        } else {
            localRepository.observeSubjects()
        }
    )
        .map<List<CustomSubject>, UiState<List<CustomSubject>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing subjects", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load subjects"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val chaptersState: StateFlow<UiState<List<StudyChapter>>> = (
        if (!currentUserId.isNullOrBlank()) {
            cloudRepository.observeChapters(currentUserId)
        } else {
            localRepository.observeChapters()
        }
    )
        .map<List<StudyChapter>, UiState<List<StudyChapter>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing chapters", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load topics"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val userSettingsState: StateFlow<UserSettings> = (
        if (!currentUserId.isNullOrBlank()) {
            cloudRepository.observeUserSettings(currentUserId)
        } else {
            localRepository.observeUserSettings()
        }
    )
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing user settings", firestoreError ?: error)
            emit(UserSettings(userId = currentUserId ?: "guest", dailyGoalMinutes = 120L, notepadText = ""))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UserSettings(userId = currentUserId ?: "guest", dailyGoalMinutes = 120L, notepadText = "")
        )

    val syllabusSummaryState: StateFlow<SyllabusSummary> = combine(
        subjectsState,
        chaptersState
    ) { subjectsUi, chaptersUi ->
        val subjects = (subjectsUi as? UiState.Success)?.data ?: emptyList()
        val chapters = (chaptersUi as? UiState.Success)?.data ?: emptyList()
        StudyDateUtils.computeSyllabusSummary(subjects, chapters)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = SyllabusSummary(emptyList(), 0, 0, 0)
    )

    val analyticsState: StateFlow<ProductivityAnalytics> = combine(
        sessionsState,
        todosState,
        userSettingsState
    ) { sessionsUi, todosUi, settings ->
        val sessions = (sessionsUi as? UiState.Success)?.data ?: emptyList()
        val todos = (todosUi as? UiState.Success)?.data ?: emptyList()
        StudyDateUtils.computeAnalytics(
            sessions = sessions,
            todos = todos,
            dailyGoalMinutes = settings.dailyGoalMinutes
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = StudyDateUtils.computeAnalytics(emptyList(), emptyList(), 120L)
    )

    val todayTodosState: StateFlow<UiState<List<DailyTodo>>> = todosState.map { state ->
        when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> {
                val today = StudyDateUtils.todayDateKey()
                UiState.Success(state.data.filter { it.dateKey == today })
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading
    )

    init {
        val uid = currentUserId
        if (!uid.isNullOrBlank()) {
            viewModelScope.launch {
                val migrated = localRepository.migrateGuestDataToCloud(cloudRepository, uid)
                if (migrated > 0) {
                    _feedbackMessages.tryEmit("Synced $migrated local item(s) to your cloud account")
                }
            }
        }

        viewModelScope.launch {
            userSettingsState.collect { settings ->
                if (!hasLocalNotepadEdits && settings.notepadText.isNotEmpty()) {
                    _notepadDraft.value = settings.notepadText
                }
            }
        }
    }

    // --- Stopwatch Controls ---

    fun startOrResumeStopwatch() {
        if (_stopwatchState.value.isRunning) return
        accumulatedStopwatchSeconds = _stopwatchState.value.elapsedSeconds
        val startMs = System.currentTimeMillis()
        stopwatchRunStartMillis = startMs
        _stopwatchState.update { it.copy(isRunning = true, hasStarted = true) }
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch {
            while (_stopwatchState.value.isRunning) {
                delay(500L)
                val origin = stopwatchRunStartMillis ?: continue
                val delta = ((System.currentTimeMillis() - origin) / 1000L).toInt().coerceAtLeast(0)
                val updatedSeconds = (accumulatedStopwatchSeconds + delta).coerceIn(0, 720 * 60)
                _stopwatchState.update { st ->
                    if (!st.isRunning) st else st.copy(elapsedSeconds = updatedSeconds)
                }
            }
        }
    }

    fun pauseStopwatch() {
        tickerJob?.cancel()
        val origin = stopwatchRunStartMillis
        if (origin != null) {
            val delta = ((System.currentTimeMillis() - origin) / 1000L).toInt().coerceAtLeast(0)
            accumulatedStopwatchSeconds = (accumulatedStopwatchSeconds + delta).coerceIn(0, 720 * 60)
        } else {
            accumulatedStopwatchSeconds = _stopwatchState.value.elapsedSeconds
        }
        stopwatchRunStartMillis = null
        _stopwatchState.update {
            it.copy(
                elapsedSeconds = accumulatedStopwatchSeconds,
                isRunning = false
            )
        }
    }

    fun resetStopwatch() {
        tickerJob?.cancel()
        accumulatedStopwatchSeconds = 0
        stopwatchRunStartMillis = null
        _stopwatchState.update {
            it.copy(
                elapsedSeconds = 0,
                isRunning = false,
                hasStarted = false
            )
        }
    }

    fun setStopwatchMinutes(minutes: Int) {
        val safeMinutes = minutes.coerceIn(0, 720)
        accumulatedStopwatchSeconds = safeMinutes * 60
        if (_stopwatchState.value.isRunning) {
            stopwatchRunStartMillis = System.currentTimeMillis()
        }
        _stopwatchState.update {
            it.copy(
                elapsedSeconds = accumulatedStopwatchSeconds,
                hasStarted = safeMinutes > 0 || it.isRunning
            )
        }
    }

    fun setSelectedSubject(subject: String) {
        _stopwatchState.update {
            it.copy(selectedSubject = subject.trim().ifBlank { "General" }.take(60))
        }
    }

    fun linkTodoToStopwatch(todo: DailyTodo) {
        _stopwatchState.update {
            it.copy(
                linkedTaskTitle = todo.title,
                selectedSubject = todo.subject.ifBlank { it.selectedSubject }
            )
        }
        if (!_stopwatchState.value.isRunning) {
            startOrResumeStopwatch()
        }
        _feedbackMessages.tryEmit("Stopwatch linked to \"${todo.title}\"")
    }

    fun clearLinkedTask() {
        _stopwatchState.update { it.copy(linkedTaskTitle = "") }
    }

    fun saveStopwatchSession(minutesOverride: Long? = null, noteOverride: String? = null) {
        val snapshot = _stopwatchState.value
        val durationToSave = (minutesOverride ?: snapshot.elapsedMinutesRounded).coerceIn(1L, 720L)
        val noteToSave = noteOverride ?: ""

        tickerJob?.cancel()
        accumulatedStopwatchSeconds = 0
        stopwatchRunStartMillis = null
        _stopwatchState.update {
            it.copy(
                elapsedSeconds = 0,
                isRunning = false,
                hasStarted = false
            )
        }

        viewModelScope.launch {
            val uid = currentUserId
            val result = if (!uid.isNullOrBlank()) {
                cloudRepository.addStudySession(
                    userId = uid,
                    subject = snapshot.selectedSubject,
                    note = noteToSave,
                    durationMinutes = durationToSave,
                    dateKey = StudyDateUtils.todayDateKey(),
                    linkedTaskTitle = snapshot.linkedTaskTitle
                )
            } else {
                localRepository.addStudySession(
                    subject = snapshot.selectedSubject,
                    note = noteToSave,
                    durationMinutes = durationToSave,
                    dateKey = StudyDateUtils.todayDateKey(),
                    linkedTaskTitle = snapshot.linkedTaskTitle
                )
            }
            result.onSuccess {
                _feedbackMessages.tryEmit("Logged ${durationToSave}m for ${snapshot.selectedSubject}")
            }.onFailure { err ->
                _feedbackMessages.tryEmit(err.localizedMessage ?: "Could not save study session")
            }
        }
    }

    // --- Quick Notepad ---

    fun onNotepadTextChanged(newText: String) {
        hasLocalNotepadEdits = true
        val clipped = newText.take(4000)
        _notepadDraft.value = clipped
        notepadSaveJob?.cancel()
        notepadSaveJob = viewModelScope.launch {
            delay(500L)
            persistNotepad(clipped)
        }
    }

    fun clearNotepad() {
        hasLocalNotepadEdits = true
        _notepadDraft.value = ""
        notepadSaveJob?.cancel()
        viewModelScope.launch {
            persistNotepad("")
        }
    }

    private suspend fun persistNotepad(text: String) {
        val uid = currentUserId
        if (!uid.isNullOrBlank()) {
            cloudRepository.updateNotepadText(uid, text)
        } else {
            localRepository.updateNotepadText(text)
        }
    }

    // --- Custom Subjects & Chapters / Topics ---

    fun addSubject(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val uid = currentUserId
            val result = if (!uid.isNullOrBlank()) {
                cloudRepository.addSubject(uid, trimmed).map { }
            } else {
                localRepository.addSubject(trimmed).map { }
            }
            result.onSuccess {
                setSelectedSubject(trimmed)
                _feedbackMessages.tryEmit("Added subject \"$trimmed\"")
            }.onFailure { err ->
                _feedbackMessages.tryEmit(err.localizedMessage ?: "Failed to add subject")
            }
        }
    }

    fun updateSubject(subjectId: String, name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val oldName = (subjectsState.value as? UiState.Success)?.data
            ?.firstOrNull { it.id == subjectId }?.name
        viewModelScope.launch {
            val uid = currentUserId
            val result = if (!uid.isNullOrBlank()) {
                cloudRepository.updateSubject(uid, subjectId, trimmed)
            } else {
                localRepository.updateSubject(subjectId, trimmed)
            }
            result.onSuccess {
                if (oldName != null && _stopwatchState.value.selectedSubject.equals(oldName, ignoreCase = true)) {
                    setSelectedSubject(trimmed)
                }
                _feedbackMessages.tryEmit("Subject updated")
            }.onFailure { err ->
                _feedbackMessages.tryEmit(err.localizedMessage ?: "Failed to update subject")
            }
        }
    }

    fun deleteSubject(subjectId: String) {
        val oldName = (subjectsState.value as? UiState.Success)?.data
            ?.firstOrNull { it.id == subjectId }?.name
        viewModelScope.launch {
            val uid = currentUserId
            val result = if (!uid.isNullOrBlank()) {
                cloudRepository.deleteSubject(uid, subjectId)
            } else {
                localRepository.deleteSubject(subjectId)
            }
            result.onSuccess {
                if (oldName != null && _stopwatchState.value.selectedSubject.equals(oldName, ignoreCase = true)) {
                    setSelectedSubject("General")
                }
                _feedbackMessages.tryEmit("Subject removed")
            }.onFailure { err ->
                _feedbackMessages.tryEmit(err.localizedMessage ?: "Failed to delete subject")
            }
        }
    }

    fun addChapter(subjectId: String, title: String) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val uid = currentUserId
            val result = if (!uid.isNullOrBlank()) {
                cloudRepository.addChapter(uid, subjectId, trimmed)
            } else {
                localRepository.addChapter(subjectId, trimmed)
            }
            result.onFailure { err ->
                _feedbackMessages.tryEmit(err.localizedMessage ?: "Failed to add topic")
            }
        }
    }

    fun toggleChapter(chapter: StudyChapter) {
        viewModelScope.launch {
            val uid = currentUserId
            val result = if (!uid.isNullOrBlank()) {
                cloudRepository.toggleChapterCompleted(uid, chapter.id, !chapter.completed)
            } else {
                localRepository.toggleChapterCompleted(chapter.id, !chapter.completed)
            }
            result.onFailure { err ->
                _feedbackMessages.tryEmit(err.localizedMessage ?: "Failed to update topic")
            }
        }
    }

    fun updateChapterTitle(chapterId: String, title: String) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val uid = currentUserId
            val result = if (!uid.isNullOrBlank()) {
                cloudRepository.updateChapterTitle(uid, chapterId, trimmed)
            } else {
                localRepository.updateChapterTitle(chapterId, trimmed)
            }
            result.onFailure { err ->
                _feedbackMessages.tryEmit(err.localizedMessage ?: "Failed to rename topic")
            }
        }
    }

    fun deleteChapter(chapterId: String) {
        viewModelScope.launch {
            val uid = currentUserId
            val result = if (!uid.isNullOrBlank()) {
                cloudRepository.deleteChapter(uid, chapterId)
            } else {
                localRepository.deleteChapter(chapterId)
            }
            result.onFailure { err ->
                _feedbackMessages.tryEmit(err.localizedMessage ?: "Failed to delete topic")
            }
        }
    }

    // --- Study Session History CRUD (with Edit time support) ---

    fun addManualSession(
        subject: String,
        note: String,
        durationMinutes: Long,
        dateKey: String
    ) {
        viewModelScope.launch {
            val uid = currentUserId
            val result = if (!uid.isNullOrBlank()) {
                cloudRepository.addStudySession(
                    userId = uid,
                    subject = subject,
                    note = note,
                    durationMinutes = durationMinutes,
                    dateKey = dateKey
                )
            } else {
                localRepository.addStudySession(
                    subject = subject,
                    note = note,
                    durationMinutes = durationMinutes,
                    dateKey = dateKey
                )
            }
            result.onSuccess {
                _feedbackMessages.tryEmit("Added ${durationMinutes}m session")
            }.onFailure { err ->
                _feedbackMessages.tryEmit(err.localizedMessage ?: "Failed to add session")
            }
        }
    }

    fun updateStudySession(
        sessionId: String,
        subject: String,
        note: String,
        durationMinutes: Long,
        dateKey: String,
        linkedTaskTitle: String
    ) {
        viewModelScope.launch {
            val uid = currentUserId
            val result = if (!uid.isNullOrBlank()) {
                cloudRepository.updateStudySession(
                    userId = uid,
                    sessionId = sessionId,
                    subject = subject,
                    note = note,
                    durationMinutes = durationMinutes,
                    dateKey = dateKey,
                    linkedTaskTitle = linkedTaskTitle
                )
            } else {
                localRepository.updateStudySession(
                    sessionId = sessionId,
                    subject = subject,
                    note = note,
                    durationMinutes = durationMinutes,
                    dateKey = dateKey,
                    linkedTaskTitle = linkedTaskTitle
                )
            }
            result.onSuccess {
                _feedbackMessages.tryEmit("Updated session to ${durationMinutes}m")
            }.onFailure { err ->
                _feedbackMessages.tryEmit(err.localizedMessage ?: "Failed to update session")
            }
        }
    }

    fun deleteStudySession(sessionId: String) {
        viewModelScope.launch {
            val uid = currentUserId
            val result = if (!uid.isNullOrBlank()) {
                cloudRepository.deleteStudySession(uid, sessionId)
            } else {
                localRepository.deleteStudySession(sessionId)
            }
            result.onSuccess {
                _feedbackMessages.tryEmit("Session deleted")
            }.onFailure { err ->
                _feedbackMessages.tryEmit(err.localizedMessage ?: "Failed to delete session")
            }
        }
    }

    // --- Today's To-Do CRUD ---

    fun addTodayTodo(title: String, subject: String, targetMinutes: Long) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val uid = currentUserId
            val result = if (!uid.isNullOrBlank()) {
                cloudRepository.addDailyTodo(
                    userId = uid,
                    title = title,
                    subject = subject,
                    targetMinutes = targetMinutes,
                    dateKey = StudyDateUtils.todayDateKey()
                )
            } else {
                localRepository.addDailyTodo(
                    title = title,
                    subject = subject,
                    targetMinutes = targetMinutes,
                    dateKey = StudyDateUtils.todayDateKey()
                )
            }
            result.onFailure { err ->
                _feedbackMessages.tryEmit(err.localizedMessage ?: "Failed to add task")
            }
        }
    }

    fun toggleTodo(todo: DailyTodo) {
        viewModelScope.launch {
            val uid = currentUserId
            val result = if (!uid.isNullOrBlank()) {
                cloudRepository.toggleTodoCompleted(
                    userId = uid,
                    todoId = todo.id,
                    completed = !todo.completed
                )
            } else {
                localRepository.toggleTodoCompleted(
                    todoId = todo.id,
                    completed = !todo.completed
                )
            }
            result.onFailure { err ->
                _feedbackMessages.tryEmit(err.localizedMessage ?: "Failed to update task")
            }
        }
    }

    fun updateTodo(todoId: String, title: String, subject: String, targetMinutes: Long) {
        viewModelScope.launch {
            val uid = currentUserId
            val result = if (!uid.isNullOrBlank()) {
                cloudRepository.updateDailyTodo(
                    userId = uid,
                    todoId = todoId,
                    title = title,
                    subject = subject,
                    targetMinutes = targetMinutes
                )
            } else {
                localRepository.updateDailyTodo(
                    todoId = todoId,
                    title = title,
                    subject = subject,
                    targetMinutes = targetMinutes
                )
            }
            result.onSuccess {
                _feedbackMessages.tryEmit("Task updated")
            }.onFailure { err ->
                _feedbackMessages.tryEmit(err.localizedMessage ?: "Failed to update task")
            }
        }
    }

    fun deleteTodo(todoId: String) {
        viewModelScope.launch {
            val uid = currentUserId
            val result = if (!uid.isNullOrBlank()) {
                cloudRepository.deleteDailyTodo(uid, todoId)
            } else {
                localRepository.deleteDailyTodo(todoId)
            }
            result.onFailure { err ->
                _feedbackMessages.tryEmit(err.localizedMessage ?: "Failed to delete task")
            }
        }
    }

    // --- Settings & Theme ---

    fun updateDailyGoal(minutes: Long) {
        viewModelScope.launch {
            val uid = currentUserId
            val result = if (!uid.isNullOrBlank()) {
                cloudRepository.updateDailyGoal(uid, minutes)
            } else {
                localRepository.updateDailyGoal(minutes)
            }
            result.onSuccess {
                _feedbackMessages.tryEmit("Daily goal set to ${minutes}m")
            }.onFailure { err ->
                _feedbackMessages.tryEmit(err.localizedMessage ?: "Failed to save daily goal")
            }
        }
    }

    fun setThemePreference(preference: ThemePreference) {
        viewModelScope.launch {
            prefsRepository.setThemePreference(preference)
        }
    }

    override fun onCleared() {
        super.onCleared()
        tickerJob?.cancel()
        notepadSaveJob?.cancel()
    }

    private companion object {
        const val TAG = "FocusVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
