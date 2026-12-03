package com.samgtu.widget.domain.logic

import com.samgtu.widget.domain.model.DaySchedule
import com.samgtu.widget.domain.model.Lesson
import com.samgtu.widget.domain.model.LessonType
import com.samgtu.widget.domain.model.WeekSchedule
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class LessonTimelineCalculatorTest {

    private fun sampleLesson(
        slot: Int,
        start: String,
        end: String,
        name: String,
    ) = Lesson(
        slotNumber = slot,
        startTime = start,
        endTime = end,
        discipline = name,
        lessonType = LessonType.LECTURE,
        auditorium = "515",
        building = "12",
        rawText = name,
    )

    private fun sampleWeek(): WeekSchedule {
        val monday = LocalDate.of(2026, 11, 30)
        return WeekSchedule(
            groupId = 32349,
            groupName = "25ИАИТ-107",
            weekNumber = 14,
            weekTypeName = "Четная неделя",
            updatedAtEpochMillis = 1_700_000_000_000L,
            days = listOf(
                DaySchedule(
                    dayNumber = 1,
                    dayName = "Понедельник",
                    dateIso = monday.toString(),
                    lessons = listOf(
                        sampleLesson(2, "09:45", "11:20", "Элективные курсы по физической культуре и спорту"),
                        sampleLesson(3, "11:50", "13:25", "Физика"),
                        sampleLesson(5, "15:40", "17:15", "Алгоритмы"),
                    ),
                ),
                DaySchedule(
                    dayNumber = 2,
                    dayName = "Вторник",
                    dateIso = monday.plusDays(1).toString(),
                    lessons = listOf(
                        sampleLesson(1, "08:00", "09:35", "Матан"),
                    ),
                ),
                DaySchedule(
                    dayNumber = 3,
                    dayName = "Среда",
                    dateIso = monday.plusDays(2).toString(),
                    lessons = listOf(
                        sampleLesson(2, "09:45", "11:20", "Базы данных"),
                    ),
                ),
            ),
        )
    }

    @Test
    fun `returns NotConfigured when no group or schedule`() {
        val state = LessonTimelineCalculator.compute(null, null, null)
        assertIs<WidgetTimelineState.NotConfigured>(state)
    }

    @Test
    fun `detects current ongoing lesson and live countdown format`() {
        val now = ZonedDateTime.of(LocalDate.of(2026, 11, 30), LocalTime.of(12, 30), SAMARA_ZONE)
        val state = LessonTimelineCalculator.compute(sampleWeek(), null, "25ИАИТ-107", now)

        val ready = assertIs<WidgetTimelineState.Ready>(state)
        assertTrue(ready.isToday)
        assertEquals("Физика", ready.currentLesson?.discipline)
        assertEquals("Алгоритмы", ready.nextLesson?.discipline)
        assertEquals("Идёт пара • ещё 55 мин", ready.statusText)
        assertEquals("до конца %s", ready.countdownFormat)
        assertNotNull(ready.countdownTargetEpochMillis)
    }

    @Test
    fun `omits short breaks and keeps only long windows`() {
        val now = ZonedDateTime.of(LocalDate.of(2026, 11, 30), LocalTime.of(9, 0), SAMARA_ZONE)
        val state = LessonTimelineCalculator.compute(sampleWeek(), null, "25ИАИТ-107", now)

        val ready = assertIs<WidgetTimelineState.Ready>(state)
        assertEquals("через %s", ready.countdownFormat)
        val breaks = ready.feedItems.filterIsInstance<WidgetFeedItem.BreakItem>()
        assertEquals(1, breaks.size)
        assertEquals("окно 2 ч 15 мин", breaks[0].label)
        assertEquals(true, breaks[0].isWindow)
    }

    @Test
    fun `filters PE and hidden disciplines`() {
        val now = ZonedDateTime.of(LocalDate.of(2026, 11, 30), LocalTime.of(9, 0), SAMARA_ZONE)
        val state = LessonTimelineCalculator.compute(
            currentWeek = sampleWeek(),
            nextWeek = null,
            groupName = "25ИАИТ-107",
            now = now,
            hidePe = true,
            hiddenDisciplines = setOf("Алгоритмы"),
        )

        val ready = assertIs<WidgetTimelineState.Ready>(state)
        assertEquals(listOf("Физика"), ready.displayLessons.map { it.discipline })
    }

    @Test
    fun `first next click after evening auto-tomorrow advances to day after tomorrow`() {
        val evening = ZonedDateTime.of(LocalDate.of(2026, 11, 30), LocalTime.of(20, 11), SAMARA_ZONE)
        val day0 = assertIs<WidgetTimelineState.Ready>(
            LessonTimelineCalculator.compute(sampleWeek(), null, "25ИАИТ-107", evening, dayOffset = 0)
        )
        assertEquals("Завтра, вторник", day0.dayTitle)

        val day1 = assertIs<WidgetTimelineState.Ready>(
            LessonTimelineCalculator.compute(sampleWeek(), null, "25ИАИТ-107", evening, dayOffset = 1)
        )
        assertEquals("Среда", day1.dayTitle)
        assertEquals("Базы данных", day1.displayLessons.single().discipline)
    }
}
