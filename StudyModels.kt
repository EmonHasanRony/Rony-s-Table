package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Keep
@IgnoreExtraProperties
data class StudySession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subject: String = "General",
    val note: String = "",
    val durationMinutes: Long = 25L,
    val dateKey: String = "",
    val linkedTaskTitle: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyTodo(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subject: String = "",
    val targetMinutes: Long = 0L,
    val completed: Boolean = false,
    val dateKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomSubject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyChapter(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subjectId: String = "",
    val title: String = "",
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dailyGoalMinutes: Long = 120L,
    val notepadText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class SubjectProgress(
    val subject: CustomSubject,
    val chapters: List<StudyChapter>,
    val completedCount: Int,
    val totalCount: Int,
    val completionPercent: Int
)

data class SyllabusSummary(
    val subjects: List<SubjectProgress>,
    val totalChapters: Int,
    val completedChapters: Int,
    val overallPercent: Int
)

data class DayBarStat(
    val dateKey: String,
    val dayLabel: String,
    val minutes: Long,
    val sessionCount: Int,
    val isToday: Boolean
)

data class SubjectStat(
    val subject: String,
    val minutes: Long,
    val sessionCount: Int,
    val fraction: Float
)

data class ProductivityAnalytics(
    val todayKey: String,
    val todayMinutes: Long,
    val todaySessionCount: Int,
    val todayTasksCompleted: Int,
    val todayTasksTotal: Int,
    val dailyGoalMinutes: Long,
    val currentStreakDays: Int,
    val longestStreakDays: Int,
    val studiedToday: Boolean,
    val weeklyTotalMinutes: Long,
    val averageSessionMinutes: Long,
    val totalAllTimeMinutes: Long,
    val totalAllTimeSessions: Int,
    val last7Days: List<DayBarStat>,
    val subjectBreakdown: List<SubjectStat>
)

object StudyDateUtils {
    private val keyFormat: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private val fullDateFormat: SimpleDateFormat
        get() = SimpleDateFormat("EEE, MMM d", Locale.getDefault())

    private val historyDateFormat: SimpleDateFormat
        get() = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())

    private val shortDayFormat: SimpleDateFormat
        get() = SimpleDateFormat("EEE", Locale.getDefault())

    private val timeFormat: SimpleDateFormat
        get() = SimpleDateFormat("h:mm a", Locale.getDefault())

    fun todayDateKey(): String = keyFormat.format(Date())

    fun dateKeyDaysAgo(daysAgo: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
        return keyFormat.format(cal.time)
    }

    fun formatTodayBanner(): String = fullDateFormat.format(Date())

    fun formatHistoryDateHeader(dateKey: String, todayKey: String = todayDateKey()): String {
        if (dateKey == todayKey) return "Today • ${formatKeyShort(dateKey)}"
        if (dateKey == dateKeyDaysAgo(1)) return "Yesterday • ${formatKeyShort(dateKey)}"
        return try {
            val parsed = keyFormat.parse(dateKey)
            if (parsed != null) historyDateFormat.format(parsed) else dateKey
        } catch (_: Exception) {
            dateKey
        }
    }

    private fun formatKeyShort(dateKey: String): String {
        return try {
            val parsed = keyFormat.parse(dateKey)
            if (parsed != null) SimpleDateFormat("MMM d", Locale.getDefault()).format(parsed) else dateKey
        } catch (_: Exception) {
            dateKey
        }
    }

    fun shortDayLabel(dateKey: String): String {
        return try {
            val parsed = keyFormat.parse(dateKey)
            if (parsed != null) shortDayFormat.format(parsed).take(3) else dateKey.takeLast(2)
        } catch (_: Exception) {
            dateKey.takeLast(2)
        }
    }

    fun formatTimestampTime(timestamp: Timestamp?): String {
        val date = timestamp?.toDate() ?: return "Just now"
        return timeFormat.format(date)
    }

    fun formatCountdown(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val mins = safe / 60
        val secs = safe % 60
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    fun formatStopwatch(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val hours = safe / 3600
        val mins = (safe % 3600) / 60
        val secs = safe % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
        } else {
            String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }

    fun formatDurationMinutes(minutes: Long): String {
        val safe = minutes.coerceAtLeast(0L)
        val hours = safe / 60
        val rem = safe % 60
        return when {
            hours > 0 && rem > 0 -> "${hours}h ${rem}m"
            hours > 0 -> "${hours}h"
            else -> "${rem}m"
        }
    }

    fun computeSyllabusSummary(
        subjects: List<CustomSubject>,
        chapters: List<StudyChapter>
    ): SyllabusSummary {
        val chaptersBySubject = chapters.groupBy { it.subjectId }
        val subjectProgressList = subjects.map { subject ->
            val subChapters = chaptersBySubject[subject.id] ?: emptyList()
            val total = subChapters.size
            val done = subChapters.count { it.completed }
            val percent = if (total > 0) ((done * 100f) / total).toInt().coerceIn(0, 100) else 0
            SubjectProgress(
                subject = subject,
                chapters = subChapters,
                completedCount = done,
                totalCount = total,
                completionPercent = percent
            )
        }
        val totalChapters = subjectProgressList.sumOf { it.totalCount }
        val completedChapters = subjectProgressList.sumOf { it.completedCount }
        val overallPercent = if (totalChapters > 0) {
            ((completedChapters * 100f) / totalChapters).toInt().coerceIn(0, 100)
        } else 0

        return SyllabusSummary(
            subjects = subjectProgressList,
            totalChapters = totalChapters,
            completedChapters = completedChapters,
            overallPercent = overallPercent
        )
    }

    fun computeStreaks(activeDateKeys: Set<String>, todayKey: String): Pair<Int, Int> {
        if (activeDateKeys.isEmpty()) return 0 to 0

        val yesterdayKey = dateKeyDaysAgo(1)
        var currentStreak = 0
        var offset = when {
            activeDateKeys.contains(todayKey) -> 0
            activeDateKeys.contains(yesterdayKey) -> 1
            else -> -1
        }
        if (offset >= 0) {
            while (activeDateKeys.contains(dateKeyDaysAgo(offset))) {
                currentStreak++
                offset++
            }
        }

        val sortedDates = activeDateKeys.mapNotNull { key ->
            try {
                keyFormat.parse(key)?.time
            } catch (_: Exception) {
                null
            }
        }.sorted()

        var longest = 0
        var run = 0
        var prevDayMillis: Long? = null
        for (timeMs in sortedDates) {
            if (prevDayMillis == null) {
                run = 1
            } else {
                val prevCal = Calendar.getInstance().apply { timeInMillis = prevDayMillis }
                prevCal.add(Calendar.DAY_OF_YEAR, 1)
                val expectedNextKey = keyFormat.format(prevCal.time)
                val currentKey = keyFormat.format(Date(timeMs))
                if (expectedNextKey == currentKey) {
                    run++
                } else {
                    run = 1
                }
            }
            if (run > longest) longest = run
            prevDayMillis = timeMs
        }
        return currentStreak to maxOf(longest, currentStreak)
    }

    fun computeAnalytics(
        sessions: List<StudySession>,
        todos: List<DailyTodo>,
        dailyGoalMinutes: Long,
        todayKey: String = todayDateKey()
    ): ProductivityAnalytics {
        val todaySessions = sessions.filter { it.dateKey == todayKey }
        val todayMinutes = todaySessions.sumOf { it.durationMinutes }
        val todayTodos = todos.filter { it.dateKey == todayKey }
        val todayCompleted = todayTodos.count { it.completed }

        val activeDates = sessions.filter { it.durationMinutes > 0L }.map { it.dateKey }.toSet()
        val (currentStreak, longestStreak) = computeStreaks(activeDates, todayKey)

        val last7Days = (6 downTo 0).map { daysAgo ->
            val key = dateKeyDaysAgo(daysAgo)
            val daySessions = sessions.filter { it.dateKey == key }
            DayBarStat(
                dateKey = key,
                dayLabel = if (daysAgo == 0) "Today" else shortDayLabel(key),
                minutes = daySessions.sumOf { it.durationMinutes },
                sessionCount = daySessions.size,
                isToday = daysAgo == 0
            )
        }

        val weeklyTotal = last7Days.sumOf { it.minutes }
        val totalAllTimeMinutes = sessions.sumOf { it.durationMinutes }
        val totalAllTimeSessions = sessions.size
        val averageSession = if (sessions.isNotEmpty()) totalAllTimeMinutes / sessions.size else 0L

        val subjectTotals = sessions
            .groupBy { it.subject.ifBlank { "General" } }
            .map { (subject, list) ->
                val mins = list.sumOf { it.durationMinutes }
                Triple(subject, mins, list.size)
            }
            .sortedByDescending { it.second }
            .take(5)

        val breakdown = subjectTotals.map { (subject, mins, count) ->
            val fraction = if (totalAllTimeMinutes > 0L) {
                (mins.toFloat() / totalAllTimeMinutes.toFloat()).coerceIn(0f, 1f)
            } else 0f
            SubjectStat(
                subject = subject,
                minutes = mins,
                sessionCount = count,
                fraction = fraction
            )
        }

        return ProductivityAnalytics(
            todayKey = todayKey,
            todayMinutes = todayMinutes,
            todaySessionCount = todaySessions.size,
            todayTasksCompleted = todayCompleted,
            todayTasksTotal = todayTodos.size,
            dailyGoalMinutes = dailyGoalMinutes.coerceIn(10L, 720L),
            currentStreakDays = currentStreak,
            longestStreakDays = longestStreak,
            studiedToday = activeDates.contains(todayKey),
            weeklyTotalMinutes = weeklyTotal,
            averageSessionMinutes = averageSession,
            totalAllTimeMinutes = totalAllTimeMinutes,
            totalAllTimeSessions = totalAllTimeSessions,
            last7Days = last7Days,
            subjectBreakdown = breakdown
        )
    }
}
