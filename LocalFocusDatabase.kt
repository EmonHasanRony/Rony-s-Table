package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "local_study_sessions")
data class LocalStudySessionEntity(
    @PrimaryKey val id: String,
    val subject: String,
    val note: String,
    val durationMinutes: Long,
    val dateKey: String,
    val linkedTaskTitle: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(tableName = "local_daily_todos")
data class LocalDailyTodoEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subject: String,
    val targetMinutes: Long,
    val completed: Boolean,
    val dateKey: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(tableName = "local_subjects")
data class LocalSubjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(tableName = "local_chapters")
data class LocalChapterEntity(
    @PrimaryKey val id: String,
    val subjectId: String,
    val title: String,
    val completed: Boolean,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Dao
interface LocalFocusDao {
    // --- Study Sessions ---
    @Query("SELECT * FROM local_study_sessions ORDER BY dateKey DESC, createdAtMillis DESC")
    fun observeSessions(): Flow<List<LocalStudySessionEntity>>

    @Query("SELECT * FROM local_study_sessions")
    suspend fun getAllSessionsOnce(): List<LocalStudySessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: LocalStudySessionEntity)

    @Query("UPDATE local_study_sessions SET subject = :subject, note = :note, durationMinutes = :durationMinutes, dateKey = :dateKey, linkedTaskTitle = :linkedTaskTitle, updatedAtMillis = :updatedAtMillis WHERE id = :id")
    suspend fun updateSession(
        id: String,
        subject: String,
        note: String,
        durationMinutes: Long,
        dateKey: String,
        linkedTaskTitle: String,
        updatedAtMillis: Long
    )

    @Query("DELETE FROM local_study_sessions WHERE id = :id")
    suspend fun deleteSessionById(id: String)

    // --- Daily Todos ---
    @Query("SELECT * FROM local_daily_todos ORDER BY completed ASC, createdAtMillis DESC")
    fun observeTodos(): Flow<List<LocalDailyTodoEntity>>

    @Query("SELECT * FROM local_daily_todos")
    suspend fun getAllTodosOnce(): List<LocalDailyTodoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTodo(todo: LocalDailyTodoEntity)

    @Query("UPDATE local_daily_todos SET completed = :completed, updatedAtMillis = :updatedAtMillis WHERE id = :id")
    suspend fun updateTodoCompleted(id: String, completed: Boolean, updatedAtMillis: Long)

    @Query("UPDATE local_daily_todos SET title = :title, subject = :subject, targetMinutes = :targetMinutes, updatedAtMillis = :updatedAtMillis WHERE id = :id")
    suspend fun updateTodo(
        id: String,
        title: String,
        subject: String,
        targetMinutes: Long,
        updatedAtMillis: Long
    )

    @Query("DELETE FROM local_daily_todos WHERE id = :id")
    suspend fun deleteTodoById(id: String)

    // --- Custom Subjects ---
    @Query("SELECT * FROM local_subjects ORDER BY createdAtMillis ASC")
    fun observeSubjects(): Flow<List<LocalSubjectEntity>>

    @Query("SELECT * FROM local_subjects")
    suspend fun getAllSubjectsOnce(): List<LocalSubjectEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubject(subject: LocalSubjectEntity)

    @Query("UPDATE local_subjects SET name = :name, updatedAtMillis = :updatedAtMillis WHERE id = :id")
    suspend fun updateSubject(id: String, name: String, updatedAtMillis: Long)

    @Query("DELETE FROM local_subjects WHERE id = :id")
    suspend fun deleteSubjectById(id: String)

    // --- Chapters / Topics ---
    @Query("SELECT * FROM local_chapters ORDER BY createdAtMillis ASC")
    fun observeChapters(): Flow<List<LocalChapterEntity>>

    @Query("SELECT * FROM local_chapters")
    suspend fun getAllChaptersOnce(): List<LocalChapterEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChapter(chapter: LocalChapterEntity)

    @Query("UPDATE local_chapters SET completed = :completed, updatedAtMillis = :updatedAtMillis WHERE id = :id")
    suspend fun updateChapterCompleted(id: String, completed: Boolean, updatedAtMillis: Long)

    @Query("UPDATE local_chapters SET title = :title, updatedAtMillis = :updatedAtMillis WHERE id = :id")
    suspend fun updateChapterTitle(id: String, title: String, updatedAtMillis: Long)

    @Query("DELETE FROM local_chapters WHERE id = :id")
    suspend fun deleteChapterById(id: String)

    @Query("DELETE FROM local_chapters WHERE subjectId = :subjectId")
    suspend fun deleteChaptersBySubjectId(subjectId: String)
}

@Database(
    entities = [
        LocalStudySessionEntity::class,
        LocalDailyTodoEntity::class,
        LocalSubjectEntity::class,
        LocalChapterEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class FocusDatabase : RoomDatabase() {
    abstract fun localFocusDao(): LocalFocusDao

    companion object {
        @Volatile
        private var INSTANCE: FocusDatabase? = null

        fun getInstance(context: Context): FocusDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FocusDatabase::class.java,
                    "focusflow_local.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { INSTANCE = it }
            }
        }
    }
}
