package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.CustomSubject
import com.example.data.model.DailyTodo
import com.example.data.model.StudyChapter
import com.example.data.model.StudyDateUtils
import com.example.data.model.StudySession
import com.example.data.model.UserSettings
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FocusRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user operation." }
        return uid
    }

    fun observeStudySessions(userId: String): Flow<List<StudySession>> = flow {
        if (userId.isBlank() || auth.currentUser?.uid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/study_sessions"
        emitAll(
            db.collection("users").document(userId).collection("study_sessions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StudySession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<StudySession> { it.dateKey }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeDailyTodos(userId: String): Flow<List<DailyTodo>> = flow {
        if (userId.isBlank() || auth.currentUser?.uid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/daily_todos"
        emitAll(
            db.collection("users").document(userId).collection("daily_todos")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DailyTodo::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<DailyTodo> { it.completed }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSubjects(userId: String): Flow<List<CustomSubject>> = flow {
        if (userId.isBlank() || auth.currentUser?.uid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/subjects"
        emitAll(
            db.collection("users").document(userId).collection("subjects")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CustomSubject::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeChapters(userId: String): Flow<List<StudyChapter>> = flow {
        if (userId.isBlank() || auth.currentUser?.uid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/chapters"
        emitAll(
            db.collection("users").document(userId).collection("chapters")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StudyChapter::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeUserSettings(userId: String): Flow<UserSettings> = flow {
        if (userId.isBlank() || auth.currentUser?.uid != userId) {
            emit(UserSettings())
            return@flow
        }
        val path = "users/$userId/settings/preferences"
        emitAll(
            db.collection("users").document(userId)
                .collection("settings").document("preferences")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        UserSettings::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: UserSettings(userId = userId, dailyGoalMinutes = 120L, notepadText = "")
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    // --- Study Sessions ---

    suspend fun addStudySession(
        userId: String,
        subject: String,
        note: String,
        durationMinutes: Long,
        dateKey: String = StudyDateUtils.todayDateKey(),
        linkedTaskTitle: String = ""
    ): Result<Unit> {
        var docPath = "users/$userId/study_sessions"
        return try {
            val uid = requireUserId(userId)
            val cleanSubject = subject.trim().ifBlank { "General" }.take(60)
            val cleanNote = note.trim().take(300)
            val cleanDuration = durationMinutes.coerceIn(1L, 720L)
            val cleanDateKey = dateKey.take(10)
            val cleanLinkedTask = linkedTaskTitle.trim().take(120)
            require(cleanDateKey.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) { "Invalid date format" }

            val docRef = db.collection("users").document(uid).collection("study_sessions").document()
            docPath = docRef.path

            docRef.set(
                mapOf(
                    "userId" to uid,
                    "subject" to cleanSubject,
                    "note" to cleanNote,
                    "durationMinutes" to cleanDuration,
                    "dateKey" to cleanDateKey,
                    "linkedTaskTitle" to cleanLinkedTask,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateStudySession(
        userId: String,
        sessionId: String,
        subject: String,
        note: String,
        durationMinutes: Long,
        dateKey: String,
        linkedTaskTitle: String
    ): Result<Unit> {
        var docPath = "users/$userId/study_sessions/$sessionId"
        return try {
            val uid = requireUserId(userId)
            require(sessionId.isNotBlank()) { "Session ID cannot be blank" }
            val cleanSubject = subject.trim().ifBlank { "General" }.take(60)
            val cleanNote = note.trim().take(300)
            val cleanDuration = durationMinutes.coerceIn(1L, 720L)
            val cleanDateKey = dateKey.take(10)
            val cleanLinkedTask = linkedTaskTitle.trim().take(120)
            require(cleanDateKey.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) { "Invalid date format" }

            val docRef = db.collection("users").document(uid)
                .collection("study_sessions").document(sessionId)
            docPath = docRef.path

            docRef.update(
                mapOf(
                    "subject" to cleanSubject,
                    "note" to cleanNote,
                    "durationMinutes" to cleanDuration,
                    "dateKey" to cleanDateKey,
                    "linkedTaskTitle" to cleanLinkedTask,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteStudySession(userId: String, sessionId: String): Result<Unit> {
        var docPath = "users/$userId/study_sessions/$sessionId"
        return try {
            val uid = requireUserId(userId)
            require(sessionId.isNotBlank()) { "Session ID cannot be blank" }
            val docRef = db.collection("users").document(uid)
                .collection("study_sessions").document(sessionId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Daily Todos ---

    suspend fun addDailyTodo(
        userId: String,
        title: String,
        subject: String = "",
        targetMinutes: Long = 0L,
        dateKey: String = StudyDateUtils.todayDateKey(),
        completed: Boolean = false
    ): Result<Unit> {
        var docPath = "users/$userId/daily_todos"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "Task title cannot be empty" }
            val cleanSubject = subject.trim().take(60)
            val cleanTarget = targetMinutes.coerceIn(0L, 720L)
            val cleanDateKey = dateKey.take(10)
            require(cleanDateKey.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) { "Invalid date format" }

            val docRef = db.collection("users").document(uid).collection("daily_todos").document()
            docPath = docRef.path

            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "subject" to cleanSubject,
                    "targetMinutes" to cleanTarget,
                    "completed" to completed,
                    "dateKey" to cleanDateKey,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleTodoCompleted(userId: String, todoId: String, completed: Boolean): Result<Unit> {
        var docPath = "users/$userId/daily_todos/$todoId"
        return try {
            val uid = requireUserId(userId)
            require(todoId.isNotBlank()) { "Todo ID cannot be blank" }
            val docRef = db.collection("users").document(uid)
                .collection("daily_todos").document(todoId)
            docPath = docRef.path

            docRef.update(
                mapOf(
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateDailyTodo(
        userId: String,
        todoId: String,
        title: String,
        subject: String,
        targetMinutes: Long
    ): Result<Unit> {
        var docPath = "users/$userId/daily_todos/$todoId"
        return try {
            val uid = requireUserId(userId)
            require(todoId.isNotBlank()) { "Todo ID cannot be blank" }
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "Task title cannot be empty" }
            val cleanSubject = subject.trim().take(60)
            val cleanTarget = targetMinutes.coerceIn(0L, 720L)

            val docRef = db.collection("users").document(uid)
                .collection("daily_todos").document(todoId)
            docPath = docRef.path

            docRef.update(
                mapOf(
                    "title" to cleanTitle,
                    "subject" to cleanSubject,
                    "targetMinutes" to cleanTarget,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteDailyTodo(userId: String, todoId: String): Result<Unit> {
        var docPath = "users/$userId/daily_todos/$todoId"
        return try {
            val uid = requireUserId(userId)
            require(todoId.isNotBlank()) { "Todo ID cannot be blank" }
            val docRef = db.collection("users").document(uid)
                .collection("daily_todos").document(todoId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Custom Subjects & Chapters ---

    suspend fun addSubject(userId: String, name: String): Result<String> {
        var docPath = "users/$userId/subjects"
        return try {
            val uid = requireUserId(userId)
            val cleanName = name.trim().take(60)
            require(cleanName.isNotEmpty()) { "Subject name cannot be empty" }

            val docRef = db.collection("users").document(uid).collection("subjects").document()
            docPath = docRef.path

            docRef.set(
                mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSubject(userId: String, subjectId: String, name: String): Result<Unit> {
        var docPath = "users/$userId/subjects/$subjectId"
        return try {
            val uid = requireUserId(userId)
            require(subjectId.isNotBlank()) { "Subject ID cannot be blank" }
            val cleanName = name.trim().take(60)
            require(cleanName.isNotEmpty()) { "Subject name cannot be empty" }

            val docRef = db.collection("users").document(uid).collection("subjects").document(subjectId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "name" to cleanName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSubject(userId: String, subjectId: String): Result<Unit> {
        var docPath = "users/$userId/subjects/$subjectId"
        return try {
            val uid = requireUserId(userId)
            require(subjectId.isNotBlank()) { "Subject ID cannot be blank" }

            // Delete child chapters first
            val chaptersSnapshot = db.collection("users").document(uid)
                .collection("chapters")
                .whereEqualTo("subjectId", subjectId)
                .get()
                .await()
            for (doc in chaptersSnapshot.documents) {
                doc.reference.delete().await()
            }

            val docRef = db.collection("users").document(uid).collection("subjects").document(subjectId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addChapter(
        userId: String,
        subjectId: String,
        title: String,
        completed: Boolean = false
    ): Result<Unit> {
        var docPath = "users/$userId/chapters"
        return try {
            val uid = requireUserId(userId)
            require(subjectId.isNotBlank()) { "Subject ID cannot be blank" }
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "Topic/chapter name cannot be empty" }

            val docRef = db.collection("users").document(uid).collection("chapters").document()
            docPath = docRef.path

            docRef.set(
                mapOf(
                    "userId" to uid,
                    "subjectId" to subjectId,
                    "title" to cleanTitle,
                    "completed" to completed,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleChapterCompleted(userId: String, chapterId: String, completed: Boolean): Result<Unit> {
        var docPath = "users/$userId/chapters/$chapterId"
        return try {
            val uid = requireUserId(userId)
            require(chapterId.isNotBlank()) { "Chapter ID cannot be blank" }
            val docRef = db.collection("users").document(uid).collection("chapters").document(chapterId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateChapterTitle(userId: String, chapterId: String, title: String): Result<Unit> {
        var docPath = "users/$userId/chapters/$chapterId"
        return try {
            val uid = requireUserId(userId)
            require(chapterId.isNotBlank()) { "Chapter ID cannot be blank" }
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "Topic/chapter name cannot be empty" }
            val docRef = db.collection("users").document(uid).collection("chapters").document(chapterId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "title" to cleanTitle,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteChapter(userId: String, chapterId: String): Result<Unit> {
        var docPath = "users/$userId/chapters/$chapterId"
        return try {
            val uid = requireUserId(userId)
            require(chapterId.isNotBlank()) { "Chapter ID cannot be blank" }
            val docRef = db.collection("users").document(uid).collection("chapters").document(chapterId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Settings & Notepad ---

    suspend fun updateDailyGoal(userId: String, dailyGoalMinutes: Long): Result<Unit> {
        var docPath = "users/$userId/settings/preferences"
        return try {
            val uid = requireUserId(userId)
            val cleanGoal = dailyGoalMinutes.coerceIn(10L, 720L)
            val docRef = db.collection("users").document(uid)
                .collection("settings").document("preferences")
            docPath = docRef.path

            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "dailyGoalMinutes" to cleanGoal,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "dailyGoalMinutes" to cleanGoal,
                        "notepadText" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateNotepadText(userId: String, notepadText: String): Result<Unit> {
        var docPath = "users/$userId/settings/preferences"
        return try {
            val uid = requireUserId(userId)
            val cleanNote = notepadText.take(4000)
            val docRef = db.collection("users").document(uid)
                .collection("settings").document("preferences")
            docPath = docRef.path

            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "notepadText" to cleanNote,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "dailyGoalMinutes" to 120L,
                        "notepadText" to cleanNote,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
