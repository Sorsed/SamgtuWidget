package com.samgtu.widget.data.parser

import com.samgtu.widget.domain.model.DaySchedule
import com.samgtu.widget.domain.model.Faculty
import com.samgtu.widget.domain.model.Lesson
import com.samgtu.widget.domain.model.LessonType
import com.samgtu.widget.domain.model.StudentGroup
import com.samgtu.widget.domain.model.WeekSchedule
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

object SamgtuHtmlAndJsonParser {

    private val json = Json { ignoreUnknownKeys = true }

    private val defaultPairTimes = mapOf(
        1 to ("08:00" to "09:35"),
        2 to ("09:45" to "11:20"),
        3 to ("11:50" to "13:25"),
        4 to ("13:35" to "15:10"),
        5 to ("15:40" to "17:15"),
        6 to ("17:25" to "19:00"),
        7 to ("19:10" to "20:45"),
        8 to ("20:55" to "22:30"),
    )

    private val defaultDayNames = mapOf(
        1 to "Понедельник",
        2 to "Вторник",
        3 to "Среда",
        4 to "Четверг",
        5 to "Пятница",
        6 to "Суббота",
        7 to "Воскресенье",
    )

    private val selectScheduleRegex = Regex(
        """<select[^>]*class\s*=\s*["'][^"']*schedule-selects[^"']*["'][^>]*>(.*?)</select>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )

    private val selectWeekRegex = Regex(
        """<select[^>]*id\s*=\s*["']schedule_weektype_select["'][^>]*>(.*?)</select>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )

    private val optionRegex = Regex(
        """<option([^>]*)>(.*?)</option>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )

    private val valueAttrRegex = Regex(
        """value\s*=\s*["']([^"']*)["']""",
        RegexOption.IGNORE_CASE,
    )

    private val boldTagRegex = Regex(
        """<b>(.*?)</b>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )

    private val htmlTagRegex = Regex("""<[^>]*>""")
    private val whitespaceRegex = Regex("""\s+""")
    private val timePairRegex = Regex("""(\d{1,2})\s*[:.]\s*(\d{2})\s*[-–—]\s*(\d{1,2})\s*[:.]\s*(\d{2})""")
    private val supTimeRegex = Regex("""(\d{1,2})\s*<sup>\s*(\d{2})\s*</sup>\s*[-–—]\s*(\d{1,2})\s*<sup>\s*(\d{2})\s*</sup>""", RegexOption.IGNORE_CASE)
    private val auditoriumRegex = Regex("""аудитория\s+([0-9a-zA-Zа-яА-ЯёЁ\-/]+)""", RegexOption.IGNORE_CASE)
    private val buildingRegex = Regex("""корпус\s*№?\s*([0-9a-zA-Zа-яА-ЯёЁ\-]+)""", RegexOption.IGNORE_CASE)

    fun parseFaculties(html: String): List<Faculty> {
        val selectMatch = selectScheduleRegex.find(html) ?: return emptyList()
        val body = selectMatch.groupValues[1]
        return optionRegex.findAll(body).mapNotNull { match ->
            val attrs = match.groupValues[1]
            val id = valueAttrRegex.find(attrs)?.groupValues?.get(1)?.trim()?.toIntOrNull()
                ?: return@mapNotNull null
            val name = cleanHtmlText(match.groupValues[2])
            if (name.isBlank()) return@mapNotNull null
            Faculty(id = id, name = name)
        }.distinctBy { it.id }.toList()
    }

    fun parseCurrentWeek(html: String): Int? {
        val selectMatch = selectWeekRegex.find(html) ?: return null
        val body = selectMatch.groupValues[1]
        val options = optionRegex.findAll(body).toList()

        val selectedOption = options.firstOrNull { match ->
            match.groupValues[1].contains("selected", ignoreCase = true)
        } ?: options.firstOrNull { match ->
            match.groupValues[2].contains("текущая", ignoreCase = true)
        } ?: return null

        return valueAttrRegex.find(selectedOption.groupValues[1])
            ?.groupValues?.get(1)
            ?.trim()
            ?.toIntOrNull()
    }

    fun calculateAcademicWeekFallback(date: LocalDate = LocalDate.now()): Int {
        val monday = date.minusDays((date.dayOfWeek.value - DayOfWeek.MONDAY.value).toLong())
        val anchorYear = if (date.monthValue >= 8) date.year else date.year - 1
        val autumnStart = LocalDate.of(anchorYear, 9, 1)
        val autumnMonday = autumnStart.minusDays((autumnStart.dayOfWeek.value - DayOfWeek.MONDAY.value).toLong())
        val springBoundary = LocalDate.of(anchorYear + 1, 1, 25)
        val springStart = LocalDate.of(anchorYear + 1, 2, 8)
        val springMonday = springStart.minusDays((springStart.dayOfWeek.value - DayOfWeek.MONDAY.value).toLong())

        val diffWeeks = if (!date.isBefore(springBoundary)) {
            ChronoUnit.WEEKS.between(springMonday, monday).toInt()
        } else {
            ChronoUnit.WEEKS.between(autumnMonday, monday).toInt()
        }
        return (diffWeeks + 1).coerceAtLeast(1)
    }

    fun parseGroups(rawJson: String, facultyId: Int, course: Int): List<StudentGroup> {
        val startIdx = rawJson.indexOfFirst { it == '[' || it == '{' }
        if (startIdx == -1) return emptyList()
        val trimmed = rawJson.substring(startIdx).trim()
        val element = runCatching { json.parseToJsonElement(trimmed) }.getOrNull() ?: return emptyList()
        val array: JsonArray = when (element) {
            is JsonArray -> element
            is JsonObject -> element["groups"]?.jsonArray ?: return emptyList()
            else -> return emptyList()
        }

        return array.mapNotNull { item ->
            val obj = item as? JsonObject ?: return@mapNotNull null
            val id = obj.intField("ID", "id") ?: return@mapNotNull null
            val rawName = obj.stringField("Name", "name") ?: return@mapNotNull null
            val formattedName = formatGroupName(rawName)
            if (formattedName.isBlank()) return@mapNotNull null
            StudentGroup(
                id = id,
                name = formattedName,
                facultyId = facultyId,
                course = course,
            )
        }
    }

    fun parseWeekSchedule(
        rawResponse: String,
        groupId: Int,
        groupName: String,
        weekNumber: Int,
        weekMonday: LocalDate,
        updatedAtEpochMillis: Long = System.currentTimeMillis(),
    ): WeekSchedule {
        val jsonStart = rawResponse.indexOf('{')
        if (jsonStart == -1) {
            return emptyWeekSchedule(groupId, groupName, weekNumber, updatedAtEpochMillis, weekMonday)
        }
        val cleanJson = rawResponse.substring(jsonStart)
        val root = runCatching { json.parseToJsonElement(cleanJson).jsonObject }.getOrNull()
            ?: return emptyWeekSchedule(groupId, groupName, weekNumber, updatedAtEpochMillis, weekMonday)

        val wd = root["wd"] as? JsonObject
            ?: return emptyWeekSchedule(groupId, groupName, weekNumber, updatedAtEpochMillis, weekMonday)

        var detectedWeekType = ""
        val days = (1..7).map { dayNum ->
            val dayObj = wd[dayNum.toString()] as? JsonObject
            val dayName = dayObj?.stringField("Name")?.let(::cleanHtmlText)
                ?.ifBlank { defaultDayNames[dayNum] ?: "День $dayNum" }
                ?: (defaultDayNames[dayNum] ?: "День $dayNum")
            val dayDate = weekMonday.plusDays((dayNum - 1).toLong())
            val atObj = dayObj?.get("at") as? JsonObject

            val lessons = mutableListOf<Lesson>()
            if (atObj != null) {
                val sortedSlots = atObj.entries.sortedBy { it.key.toIntOrNull() ?: Int.MAX_VALUE }
                for ((slotKey, slotElement) in sortedSlots) {
                    val slotNum = slotKey.toIntOrNull() ?: continue
                    val slotObj = slotElement as? JsonObject ?: continue
                    val cells = slotObj["Cells"] as? JsonArray ?: continue
                    val slotNameHtml = slotObj.stringField("Name").orEmpty()

                    for (cellEl in cells) {
                        val cellObj = cellEl as? JsonObject ?: continue
                        val cellHtml = cellObj.stringField("CellName").orEmpty()
                        if (cellHtml.isBlank()) continue

                        if (detectedWeekType.isBlank()) {
                            detectedWeekType = cellObj.stringField("WeekTypeName").orEmpty().trim()
                        }

                        val timeHtml = cellObj.stringField("AuditoriumTimeNameM")
                            ?: cellObj.stringField("AuditoriumTimeName")
                            ?: slotNameHtml
                        val (startTime, endTime) = extractTimeRange(timeHtml, slotNum)
                        lessons += parseLessonCell(
                            slotNumber = slotNum,
                            startTime = startTime,
                            endTime = endTime,
                            cellHtml = cellHtml,
                        )
                    }
                }
            }

            DaySchedule(
                dayNumber = dayNum,
                dayName = dayName,
                dateIso = dayDate.toString(),
                lessons = lessons,
            )
        }

        return WeekSchedule(
            groupId = groupId,
            groupName = groupName,
            weekNumber = weekNumber,
            weekTypeName = detectedWeekType,
            updatedAtEpochMillis = updatedAtEpochMillis,
            days = days,
        )
    }

    private fun parseLessonCell(
        slotNumber: Int,
        startTime: String,
        endTime: String,
        cellHtml: String,
    ): Lesson {
        val boldRaw = boldTagRegex.find(cellHtml)?.groupValues?.get(1)
        val fullClean = cleanHtmlText(cellHtml)
        val headerClean = boldRaw?.let(::cleanHtmlText) ?: fullClean

        val lessonType = detectLessonType(fullClean)
        val discipline = extractDisciplineName(headerClean)
        val auditorium = auditoriumRegex.find(fullClean)?.groupValues?.get(1)?.trim().orEmpty()
        val building = buildingRegex.find(fullClean)?.groupValues?.get(1)?.trim().orEmpty()

        return Lesson(
            slotNumber = slotNumber,
            startTime = startTime,
            endTime = endTime,
            discipline = discipline,
            lessonType = lessonType,
            auditorium = auditorium,
            building = building,
            rawText = fullClean,
        )
    }

    private fun extractDisciplineName(header: String): String {
        val typeSuffixes = listOf(
            ", лабораторные занятия",
            ", практические занятия",
            ", лекция",
            ", практика",
            ", экзамен",
            ", зачет",
            ", зачёт",
            ", консультация",
        )
        var result = header.trim()
        for (suffix in typeSuffixes) {
            if (result.endsWith(suffix, ignoreCase = true)) {
                result = result.dropLast(suffix.length).trim()
                break
            }
        }
        return result.ifBlank { header }
    }

    private fun detectLessonType(text: String): LessonType {
        val lower = text.lowercase()
        return when {
            "лекц" in lower -> LessonType.LECTURE
            "лаборатор" in lower -> LessonType.LAB
            "практи" in lower -> LessonType.PRACTICE
            "экзам" in lower -> LessonType.EXAM
            else -> LessonType.OTHER
        }
    }

    private fun extractTimeRange(rawTimeHtml: String, slotNumber: Int): Pair<String, String> {
        supTimeRegex.find(rawTimeHtml)?.let { m ->
            return padHour(m.groupValues[1], m.groupValues[2]) to padHour(m.groupValues[3], m.groupValues[4])
        }
        val clean = cleanHtmlText(rawTimeHtml)
        timePairRegex.find(clean)?.let { m ->
            return padHour(m.groupValues[1], m.groupValues[2]) to padHour(m.groupValues[3], m.groupValues[4])
        }
        return defaultPairTimes[slotNumber] ?: ("00:00" to "00:00")
    }

    private fun padHour(h: String, m: String): String =
        "${h.padStart(2, '0')}:${m.padStart(2, '0')}"

    private fun formatGroupName(raw: String): String {
        val trimmed = cleanHtmlText(raw)
        val tail = trimmed.substringAfterLast(' ').ifBlank { trimmed }
        return tail.uppercase()
    }

    private fun emptyWeekSchedule(
        groupId: Int,
        groupName: String,
        weekNumber: Int,
        updatedAtEpochMillis: Long,
        weekMonday: LocalDate,
    ): WeekSchedule = WeekSchedule(
        groupId = groupId,
        groupName = groupName,
        weekNumber = weekNumber,
        weekTypeName = "",
        updatedAtEpochMillis = updatedAtEpochMillis,
        days = (1..7).map { dayNum ->
            DaySchedule(
                dayNumber = dayNum,
                dayName = defaultDayNames[dayNum] ?: "День $dayNum",
                dateIso = weekMonday.plusDays((dayNum - 1).toLong()).toString(),
                lessons = emptyList(),
            )
        },
    )

    fun cleanHtmlText(raw: String): String {
        val noTags = htmlTagRegex.replace(raw, " ")
        val decoded = noTags
            .replace("&nbsp;", " ")
            .replace("&quot;", "\"")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&#8470;", "№")
            .replace("\u00a0", " ")
            .replace("^", "")
        return whitespaceRegex.replace(decoded, " ").trim()
    }

    private fun JsonObject.stringField(vararg keys: String): String? {
        for (k in keys) {
            val v = this[k]?.jsonPrimitive?.contentOrNull
            if (v != null) return v
        }
        return null
    }

    private fun JsonObject.intField(vararg keys: String): Int? {
        for (k in keys) {
            val p = this[k] as? JsonElement ?: continue
            val intVal = p.jsonPrimitive.intOrNull ?: p.jsonPrimitive.contentOrNull?.toIntOrNull()
            if (intVal != null) return intVal
        }
        return null
    }
}
