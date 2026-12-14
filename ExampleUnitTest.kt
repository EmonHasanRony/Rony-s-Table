package com.example

import com.example.data.model.DailyTodo
import com.example.data.model.StudyDateUtils
import com.example.data.model.StudySession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun formatCountdown_formatsMinutesAndSeconds() {
        assertEquals("25:00", StudyDateUtils.formatCountdown(25 * 60))
        assertEquals("00:09", StudyDateUtils.formatCountdown(9))
        assertEquals("00:00", StudyDateUtils.formatCountdown(-5))
    }

    @Test
    fun formatDurationMinutes_formatsHoursAndMinutes() {
        assertEquals("45m", StudyDateUtils.formatDurationMinutes(45))
        assertEquals("1h", StudyDateUtils.formatDurationMinutes(60))
        assertEquals("1h 30m", StudyDateUtils.formatDurationMinutes(90))
    }

    @Test
    fun computeStreaks_calculatesCurrentAndLongest() {
        val today = StudyDateUtils.todayDateKey()
        val yesterday = StudyDateUtils.dateKeyDaysAgo(1)
        val twoDaysAgo = StudyDateUtils.dateKeyDaysAgo(2)
        val fiveDaysAgo = StudyDateUtils.dateKeyDaysAgo(5)
        val sixDaysAgo = StudyDateUtils.dateKeyDaysAgo(6)

        val (current, longest) = StudyDateUtils.computeStreaks(
            activeDateKeys = setOf(today, yesterday, twoDaysAgo, fiveDaysAgo, sixDaysAgo),
            todayKey = today
        )
        assertEquals(3, current)
        assertEquals(3, longest)
    }

    @Test
    fun computeAnalytics_aggregatesTodayAndSubjectsCorrectly() {
        val today = StudyDateUtils.todayDateKey()
        val yesterday = StudyDateUtils.dateKeyDaysAgo(1)
        val sessions = listOf(
            StudySession(id = "1", subject = "Math", durationMinutes = 40, dateKey = today),
            StudySession(id = "2", subject = "Coding", durationMinutes = 50, dateKey = today),
            StudySession(id = "3", subject = "Math", durationMinutes = 30, dateKey = yesterday)
        )
        val todos = listOf(
            DailyTodo(id = "t1", title = "Task 1", completed = true, dateKey = today),
            DailyTodo(id = "t2", title = "Task 2", completed = false, dateKey = today),
            DailyTodo(id = "t3", title = "Old task", completed = true, dateKey = yesterday)
        )

        val analytics = StudyDateUtils.computeAnalytics(sessions, todos, dailyGoalMinutes = 120L, todayKey = today)
        assertEquals(90L, analytics.todayMinutes)
        assertEquals(2, analytics.todaySessionCount)
        assertEquals(1, analytics.todayTasksCompleted)
        assertEquals(2, analytics.todayTasksTotal)
        assertEquals(2, analytics.currentStreakDays)
        assertEquals(120L, analytics.weeklyTotalMinutes)
        assertEquals(40L, analytics.averageSessionMinutes)
        assertTrue(analytics.studiedToday)
        assertEquals("Math", analytics.subjectBreakdown.first().subject)
        assertEquals(70L, analytics.subjectBreakdown.first().minutes)
    }

    @Test
    fun formatStopwatch_formatsMinutesAndHours() {
        assertEquals("00:00", StudyDateUtils.formatStopwatch(0))
        assertEquals("05:09", StudyDateUtils.formatStopwatch(309))
        assertEquals("1:01:05", StudyDateUtils.formatStopwatch(3665))
    }

    @Test
    fun computeSyllabusSummary_calculatesSubjectAndOverallPercentages() {
        val subj1 = com.example.data.model.CustomSubject(id = "s1", name = "Physics")
        val subj2 = com.example.data.model.CustomSubject(id = "s2", name = "Chemistry")
        val chapters = listOf(
            com.example.data.model.StudyChapter(id = "c1", subjectId = "s1", title = "Kinematics", completed = true),
            com.example.data.model.StudyChapter(id = "c2", subjectId = "s1", title = "Optics", completed = false),
            com.example.data.model.StudyChapter(id = "c3", subjectId = "s2", title = "Bonds", completed = true),
            com.example.data.model.StudyChapter(id = "c4", subjectId = "s2", title = "Acids", completed = true)
        )

        val summary = StudyDateUtils.computeSyllabusSummary(listOf(subj1, subj2), chapters)
        assertEquals(4, summary.totalChapters)
        assertEquals(3, summary.completedChapters)
        assertEquals(75, summary.overallPercent)
        assertEquals(50, summary.subjects[0].completionPercent)
        assertEquals(100, summary.subjects[1].completionPercent)
    }
}
