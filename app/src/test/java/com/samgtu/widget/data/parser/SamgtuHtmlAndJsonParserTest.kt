package com.samgtu.widget.data.parser

import com.samgtu.widget.domain.model.LessonType
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class SamgtuHtmlAndJsonParserTest {

    @Test
    fun `parses faculties and current week from schedule page html`() {
        val html = """
            <html><body>
              <select class="form-control schedule-selects">
                <option value="">Выберите факультет</option>
                <option value="104717">Институт автоматики и информационных технологий</option>
                <option value="104718">Теплоэнергетический факультет</option>
              </select>
              <select id="schedule_weektype_select">
                <option value="13">13 неделя</option>
                <option value="14" selected="selected">14 неделя (текущая)</option>
              </select>
            </body></html>
        """.trimIndent()

        val faculties = SamgtuHtmlAndJsonParser.parseFaculties(html)
        assertEquals(2, faculties.size)
        assertEquals(104717, faculties[0].id)
        assertEquals("Институт автоматики и информационных технологий", faculties[0].name)

        val currentWeek = SamgtuHtmlAndJsonParser.parseCurrentWeek(html)
        assertEquals(14, currentWeek)
    }

    @Test
    fun `parses groups json cleanly`() {
        val json = """
            [
              {"ID": 32349, "Name": "2 курс - 25ИАИТ-107"},
              {"ID": "32350", "Name": "25ИАИТ-108"}
            ]
        """.trimIndent()

        val groups = SamgtuHtmlAndJsonParser.parseGroups(json, facultyId = 104717, course = 2)
        assertEquals(2, groups.size)
        assertEquals(32349, groups[0].id)
        assertEquals("25ИАИТ-107", groups[0].name)
        assertEquals(32350, groups[1].id)
        assertEquals("25ИАИТ-108", groups[1].name)
    }

    @Test
    fun `parses real samgtu getschedule json with prefix and html tags`() {
        val raw = """
            warning_prefix_before_json
            {
              "wd": {
                "1": {
                  "Name": "Понедельник",
                  "at": {
                    "2": {
                      "Name": "9<sup>45</sup>-11<sup>20</sup>",
                      "Cells": [
                        {
                          "WeekTypeName": "Четная неделя",
                          "CellName": "<b>Элективные\u00a0курсы\u00a0по\u00a0физической\u00a0культуре\u00a0и\u00a0спорту, практические занятия</b><br/>аудитория  ",
                          "AuditoriumTimeNameM": "<u>9:45-11:20</u>"
                        }
                      ]
                    },
                    "3": {
                      "Name": "11<sup>50</sup>-13<sup>25</sup>",
                      "Cells": [
                        {
                          "WeekTypeName": "Четная неделя",
                          "CellName": "<b>Язык\u00a0программирования\u00a0С#, лабораторные занятия</b><br/>аудитория 515 корпус №\u00a012",
                          "AuditoriumTimeNameM": "<u>11:50-13:25</u>"
                        }
                      ]
                    }
                  }
                }
              }
            }
        """.trimIndent()

        val week = SamgtuHtmlAndJsonParser.parseWeekSchedule(
            rawResponse = raw,
            groupId = 32349,
            groupName = "25ИАИТ-107",
            weekNumber = 14,
            weekMonday = LocalDate.of(2026, 11, 30),
            updatedAtEpochMillis = 123456L,
        )

        assertEquals(14, week.weekNumber)
        assertEquals("Четная неделя", week.weekTypeName)
        assertEquals(7, week.days.size)

        val monday = week.days[0]
        assertEquals("Понедельник", monday.dayName)
        assertEquals("2026-11-30", monday.dateIso)
        assertEquals(2, monday.lessons.size)

        val peLesson = monday.lessons[0]
        assertEquals("09:45", peLesson.startTime)
        assertEquals("11:20", peLesson.endTime)
        assertEquals(LessonType.PRACTICE, peLesson.lessonType)

        val csharpLesson = monday.lessons[1]
        assertEquals("11:50", csharpLesson.startTime)
        assertEquals("13:25", csharpLesson.endTime)
        assertEquals("Язык программирования С#", csharpLesson.discipline)
        assertEquals(LessonType.LAB, csharpLesson.lessonType)
        assertEquals("515", csharpLesson.auditorium)
        assertEquals("12", csharpLesson.building)
        assertNotNull(csharpLesson.rawText)
    }
}
