package com.example.data.local

import com.example.data.model.CustomSubject
import com.example.data.model.DailyTodo
import com.example.data.model.StudyChapter
import com.example.data.model.StudyDateUtils
import com.example.data.model.StudySession
import com.example.data.model.UserSettings
import com.example.data.preferences.ThemePreferencesRepository
import com.example.data.remote.FocusRepository
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.Date
import java.util.UUID

class LocalFocusRepository(
    private val dao: LocalFocusDao,
    private val prefsRepository: ThemePreferencesRepository
) {
    fun observeStudySessions(): Flow<List<StudySession>> = dao.observeSessions().map { list ->
        list.map { entity ->
            StudySession(
                id = entity.id,
                userId = "guest",
                subject = entity.subject,
                note = entity.note,
                durationMinutes = entity.durationMinutes,
                dateKey = entity.dateKey,
                linkedTaskTitle = entity.linkedTaskTitle,
                createdAt = Timestamp(Date(entity.createdAtMillis)),
                updatedAt = Timestamp(Date(entity.updatedAtMillis))
            )
        }
    }

    fun observeDailyTodos(): Flow<List<DailyTodo>> = dao.observeTodos().map { list ->
        list.map { entity ->
            DailyTodo(
                id = entity.id,
                userId = "guest",
                title = entity.title,
                subject = entity.subject,
                targetMinutes = entity.targetMinutes,
                completed = entity.completed,
                dateKey = entity.dateKey,
                createdAt = Timestamp(Date(entity.createdAtMillis)),
                updatedAt = Timestamp(Date(entity.updatedAtMillis))
            )
        }
    }

    fun observeSubjects(): Flow<List<CustomSubject>> = dao.observeSubjects().map { list ->
        list.map { entity ->
            CustomSubject(
                id = entity.id,
                userId = "guest",
                name = entity.name,
                createdAt = Timestamp(Date(entity.createdAtMillis)),
                updatedAt = Timestamp(Date(entity.updatedAtMillis))
            )
        }
    }

    fun observeChapters(): Flow<List<StudyChapter>> = dao.observeChapters().map { list ->
        list.map { entity ->
            StudyChapter(
                id = entity.id,
                userId = "guest",
                subjectId = entity.subjectId,
                title = entity.title,
                completed = entity.completed,
                createdAt = Timestamp(Date(entity.createdAtMillis)),
                updatedAt = Timestamp(Date(entity.updatedAtMillis))
            )
        }
    }

    fun observeUserSettings(): Flow<UserSettings> = combine(
        prefsRepository.localDailyGoalMinutes,
        prefsRepository.localNotepadText
    ) { goal, note ->
        UserSettings(
            id = "preferences",
            userId = "guest",
            dailyGoalMinutes = goal,
            notepadText = note
        )
    }

    suspend fun addStudySession(
        subject: String,
        note: String,
        durationMinutes: Long,
        dateKey: String = StudyDateUtils.todayDateKey(),
        linkedTaskTitle: String = ""
    ): Result<Unit> = runCatching {
        val now = System.currentTimeMillis()
        dao.upsertSession(
            LocalStudySessionEntity(
                id = UUID.randomUUID().toString(),
                subject = subject.trim().ifBlank { "General" }.take(60),
                note = note.trim().take(300),
                durationMinutes = durationMinutes.coerceIn(1L, 720L),
                dateKey = dateKey.take(10),
                linkedTaskTitle = linkedTaskTitle.trim().take(120),
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
    }

    suspend fun updateStudySession(
        sessionId: String,
        subject: String,
        note: String,
        durationMinutes: Long,
        dateKey: String,
        linkedTaskTitle: String
    ): Result<Unit> = runCatching {
        dao.updateSession(
            id = sessionId,
            subject = subject.trim().ifBlank { "General" }.take(60),
            note = note.trim().take(300),
            durationMinutes = durationMinutes.coerceIn(1L, 720L),
            dateKey = dateKey.take(10),
            linkedTaskTitle = linkedTaskTitle.trim().take(120),
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    suspend fun deleteStudySession(sessionId: String): Result<Unit> = runCatching {
        dao.deleteSessionById(sessionId)
    }

    suspend fun addDailyTodo(
        title: String,
        subject: String = "",
        targetMinutes: Long = 0L,
        dateKey: String = StudyDateUtils.todayDateKey()
    ): Result<Unit> = runCatching {
        val cleanTitle = title.trim().take(120)
        require(cleanTitle.isNotEmpty()) { "Task title cannot be empty" }
        val now = System.currentTimeMillis()
        dao.upsertTodo(
            LocalDailyTodoEntity(
                id = UUID.randomUUID().toString(),
                title = cleanTitle,
                subject = subject.trim().take(60),
                targetMinutes = targetMinutes.coerceIn(0L, 720L),
                completed = false,
                dateKey = dateKey.take(10),
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
    }

    suspend fun toggleTodoCompleted(todoId: String, completed: Boolean): Result<Unit> = runCatching {
        dao.updateTodoCompleted(todoId, completed, System.currentTimeMillis())
    }

    suspend fun updateDailyTodo(
        todoId: String,
        title: String,
        subject: String,
        targetMinutes: Long
    ): Result<Unit> = runCatching {
        val cleanTitle = title.trim().take(120)
        require(cleanTitle.isNotEmpty()) { "Task title cannot be empty" }
        dao.updateTodo(
            id = todoId,
            title = cleanTitle,
            subject = subject.trim().take(60),
            targetMinutes = targetMinutes.coerceIn(0L, 720L),
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    suspend fun deleteDailyTodo(todoId: String): Result<Unit> = runCatching {
        dao.deleteTodoById(todoId)
    }

    suspend fun addSubject(name: String): Result<String> = runCatching {
        val cleanName = name.trim().take(60)
        require(cleanName.isNotEmpty()) { "Subject name cannot be empty" }
        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        dao.upsertSubject(
            LocalSubjectEntity(
                id = id,
                name = cleanName,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
        id
    }

    suspend fun updateSubject(subjectId: String, name: String): Result<Unit> = runCatching {
        val cleanName = name.trim().take(60)
        require(cleanName.isNotEmpty()) { "Subject name cannot be empty" }
        dao.updateSubject(subjectId, cleanName, System.currentTimeMillis())
    }

    suspend fun deleteSubject(subjectId: String): Result<Unit> = runCatching {
        dao.deleteChaptersBySubjectId(subjectId)
        dao.deleteSubjectById(subjectId)
    }

    suspend fun addChapter(subjectId: String, title: String): Result<Unit> = runCatching {
        val cleanTitle = title.trim().take(120)
        require(cleanTitle.isNotEmpty()) { "Topic/chapter name cannot be empty" }
        val now = System.currentTimeMillis()
        dao.upsertChapter(
            LocalChapterEntity(
                id = UUID.randomUUID().toString(),
                subjectId = subjectId,
                title = cleanTitle,
                completed = false,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
    }

    suspend fun toggleChapterCompleted(chapterId: String, completed: Boolean): Result<Unit> = runCatching {
        dao.updateChapterCompleted(chapterId, completed, System.currentTimeMillis())
    }

    suspend fun updateChapterTitle(chapterId: String, title: String): Result<Unit> = runCatching {
        val cleanTitle = title.trim().take(120)
        require(cleanTitle.isNotEmpty()) { "Topic/chapter name cannot be empty" }
        dao.updateChapterTitle(chapterId, cleanTitle, System.currentTimeMillis())
    }

    suspend fun deleteChapter(chapterId: String): Result<Unit> = runCatching {
        dao.deleteChapterById(chapterId)
    }

    suspend fun updateDailyGoal(dailyGoalMinutes: Long): Result<Unit> = runCatching {
        prefsRepository.setLocalDailyGoalMinutes(dailyGoalMinutes.coerceIn(10L, 720L))
    }

    suspend fun updateNotepadText(text: String): Result<Unit> = runCatching {
        prefsRepository.setLocalNotepadText(text.take(4000))
    }

    suspend fun migrateGuestDataToCloud(cloudRepository: FocusRepository, userId: String): Int {
        val localSessions = dao.getAllSessionsOnce()
        val localTodos = dao.getAllTodosOnce()
        val localSubjects = dao.getAllSubjectsOnce()
        val localChapters = dao.getAllChaptersOnce()
        val localNote = prefsRepository.localNotepadText.first()
        val localGoal = prefsRepository.localDailyGoalMinutes.first()

        var migratedCount = 0

        // Migrate custom subjects and remap their chapter subjectIds
        val subjectIdMap = mutableMapOf<String, String>()
        for (subject in localSubjects) {
            val res = cloudRepository.addSubject(userId, subject.name)
            res.onSuccess { newCloudSubjectId ->
                subjectIdMap[subject.id] = newCloudSubjectId
                dao.deleteSubjectById(subject.id)
                migratedCount++
            }
        }
        for (chapter in localChapters) {
            val mappedSubjectId = subjectIdMap[chapter.subjectId] ?: continue
            val res = cloudRepository.addChapter(
                userId = userId,
                subjectId = mappedSubjectId,
                title = chapter.title,
                completed = chapter.completed
            )
            if (res.isSuccess) {
                dao.deleteChapterById(chapter.id)
                migratedCount++
            }
        }

        for (session in localSessions) {
            val res = cloudRepository.addStudySession(
                userId = userId,
                subject = session.subject,
                note = session.note,
                durationMinutes = session.durationMinutes,
                dateKey = session.dateKey,
                linkedTaskTitle = session.linkedTaskTitle
            )
            if (res.isSuccess) {
                dao.deleteSessionById(session.id)
                migratedCount++
            }
        }
        for (todo in localTodos) {
            val res = cloudRepository.addDailyTodo(
                userId = userId,
                title = todo.title,
                subject = todo.subject,
                targetMinutes = todo.targetMinutes,
                dateKey = todo.dateKey,
                completed = todo.completed
            )
            if (res.isSuccess) {
                dao.deleteTodoById(todo.id)
                migratedCount++
            }
        }
        if (localGoal != 120L) {
            cloudRepository.updateDailyGoal(userId, localGoal)
        }
        if (localNote.isNotBlank()) {
            cloudRepository.updateNotepadText(userId, localNote)
            prefsRepository.setLocalNotepadText("")
        }
        return migratedCount
    }
}
