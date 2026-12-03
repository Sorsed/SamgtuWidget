package com.samgtu.widget.domain.logic

import androidx.compose.runtime.Immutable
import com.samgtu.widget.domain.model.Lesson
import com.samgtu.widget.domain.model.WeekSchedule
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

val SAMARA_ZONE: ZoneId = ZoneId.of("Europe/Samara")

@Immutable
sealed interface WidgetFeedItem {
    @Immutable
    data class LessonItem(
        val lesson: Lesson,
        val isCurrent: Boolean,
    ) : WidgetFeedItem

    @Immutable
    data class BreakItem(
        val id: String,
        val label: String,
        val isWindow: Boolean,
    ) : WidgetFeedItem
}

@Immutable
sealed interface WidgetTimelineState {
    @Immutable
    data object NotConfigured : WidgetTimelineState

    @Immutable
    data class Empty(
        val groupName: String,
        val title: String,
        val subtitle: String,
        val dayTitle: String = "",
        val dateLabel: String = "",
        val weekLabel: String = "",
        val dayOffset: Int = 0,
        val canGoPrev: Boolean = false,
        val canGoNext: Boolean = false,
    ) : WidgetTimelineState

    @Immutable
    data class Ready(
        val groupName: String,
        val dayTitle: String,
        val dateLabel: String,
        val weekLabel: String,
        val isToday: Boolean,
        val dayOffset: Int,
        val canGoPrev: Boolean,
        val canGoNext: Boolean,
        val statusText: String,
        val countdownTargetEpochMillis: Long?,
        val countdownFormat: String?,
        val currentLesson: Lesson?,
        val nextLesson: Lesson?,
        val displayLessons: List<Lesson>,
        val feedItems: List<WidgetFeedItem>,
        val nextBoundaryEpochMillis: Long?,
        val updatedAtLabel: String,
    ) : WidgetTimelineState
}

object LessonTimelineCalculator {

    private const val MIN_WINDOW_MINUTES = 45L
    private val russianLocale = Locale("ru", "RU")
    private val dateDisplayFormatter = DateTimeFormatter.ofPattern("d MMM", russianLocale)
    private val updatedFormatter = DateTimeFormatter.ofPattern("HH:mm", russianLocale)
    private val peKeywords = listOf(
        "физической культуре",
        "физическая культура",
        "физкультур",
    )

    fun isPeLesson(lesson: Lesson): Boolean {
        val norm = lesson.discipline.lowercase(russianLocale)
        return peKeywords.any { it in norm }
    }

    fun filterLessons(
        lessons: List<Lesson>,
        hidePe: Boolean,
        hiddenDisciplines: Set<String>,
    ): List<Lesson> {
        val hiddenNormalized = hiddenDisciplines.map { it.trim().lowercase(russianLocale) }.toSet()
        return lessons.filter { lesson ->
            if (hidePe && isPeLesson(lesson)) return@filter false
            if (lesson.discipline.trim().lowercase(russianLocale) in hiddenNormalized) return@filter false
            true
        }
    }

    fun compute(
        currentWeek: WeekSchedule?,
        nextWeek: WeekSchedule?,
        groupName: String?,
        now: ZonedDateTime = ZonedDateTime.now(SAMARA_ZONE),
        dayOffset: Int = 0,
        hidePe: Boolean = false,
        hiddenDisciplines: Set<String> = emptySet(),
    ): WidgetTimelineState {
        if (groupName.isNullOrBlank() || currentWeek == null) {
            return WidgetTimelineState.NotConfigured
        }

        val todayDate = now.toLocalDate()
        val nowTime = now.toLocalTime()

        val allDays = buildList {
            addAll(currentWeek.days.map { it to currentWeek })
            if (nextWeek != null && nextWeek.weekNumber != currentWeek.weekNumber) {
                addAll(nextWeek.days.map { it to nextWeek })
            }
        }

        val todayPair = allDays.firstOrNull { (day, _) -> day.dateIso == todayDate.toString() }
        val todayLessons = filterLessons(todayPair?.first?.lessons.orEmpty(), hidePe, hiddenDisciplines)
            .sortedBy { parseTimeOrNull(it.startTime) ?: LocalTime.MAX }

        val currentLesson = todayLessons.firstOrNull { lesson ->
            val start = parseTimeOrNull(lesson.startTime) ?: return@firstOrNull false
            val end = parseTimeOrNull(lesson.endTime) ?: return@firstOrNull false
            !nowTime.isBefore(start) && nowTime.isBefore(end)
        }

        val upcomingToday = todayLessons.filter { lesson ->
            val start = parseTimeOrNull(lesson.startTime) ?: return@filter false
            start.isAfter(nowTime)
        }

        val hasTodayRemaining = currentLesson != null || upcomingToday.isNotEmpty()
        val nextStudyPair = if (!hasTodayRemaining) {
            allDays
                .filter { (day, _) ->
                    val d = parseDateOrNull(day.dateIso)
                    d != null && d.isAfter(todayDate) && filterLessons(day.lessons, hidePe, hiddenDisciplines).isNotEmpty()
                }
                .minByOrNull { (day, _) -> day.dateIso }
        } else {
            null
        }

        val anchorDate = when {
            hasTodayRemaining -> todayDate
            nextStudyPair != null -> parseDateOrNull(nextStudyPair.first.dateIso) ?: todayDate
            else -> todayDate
        }

        val browsableDays = allDays
            .filter { (day, _) ->
                val d = parseDateOrNull(day.dateIso)
                d != null && !d.isBefore(anchorDate)
            }
            .sortedBy { (day, _) -> day.dateIso }

        val maxOffset = (browsableDays.size - 1).coerceAtLeast(0)
        val clampedOffset = dayOffset.coerceIn(0, maxOffset)

        if (clampedOffset > 0 && browsableDays.isNotEmpty()) {
            val (targetDay, targetWeek) = browsableDays[clampedOffset]
            val targetDate = parseDateOrNull(targetDay.dateIso)
            val filtered = filterLessons(targetDay.lessons, hidePe, hiddenDisciplines)
                .sortedBy { parseTimeOrNull(it.startTime) ?: LocalTime.MAX }
            val dayTitle = formatDayHeading(targetDate, todayDate, targetDay.dayName)
            val dateLabel = formatDate(targetDay.dateIso)
            val weekLabel = formatWeekLabel(targetWeek)

            if (filtered.isEmpty()) {
                return WidgetTimelineState.Empty(
                    groupName = groupName,
                    title = "Пар нет",
                    subtitle = "В этот день занятий нет",
                    dayTitle = dayTitle,
                    dateLabel = dateLabel,
                    weekLabel = weekLabel,
                    dayOffset = clampedOffset,
                    canGoPrev = true,
                    canGoNext = clampedOffset < maxOffset,
                )
            }

            return WidgetTimelineState.Ready(
                groupName = groupName,
                dayTitle = dayTitle,
                dateLabel = dateLabel,
                weekLabel = weekLabel,
                isToday = false,
                dayOffset = clampedOffset,
                canGoPrev = true,
                canGoNext = clampedOffset < maxOffset,
                statusText = "${filtered.size} ${pluralLessons(filtered.size)}",
                countdownTargetEpochMillis = null,
                countdownFormat = null,
                currentLesson = null,
                nextLesson = filtered.firstOrNull(),
                displayLessons = filtered,
                feedItems = buildFeedItems(filtered, currentLesson = null),
                nextBoundaryEpochMillis = nextMidnightEpochMillis(now),
                updatedAtLabel = formatUpdated(targetWeek.updatedAtEpochMillis, now.zone),
            )
        }

        if (hasTodayRemaining) {
            val day = todayPair!!.first
            val week = todayPair.second
            val nextLesson = upcomingToday.firstOrNull()

            var countdownTargetMs: Long? = null
            var countdownFmt: String? = null
            val statusText = when {
                currentLesson != null -> {
                    val end = parseTimeOrNull(currentLesson.endTime)
                    if (end != null) {
                        countdownTargetMs = ZonedDateTime.of(todayDate, end, now.zone).toInstant().toEpochMilli()
                        countdownFmt = "до конца %s"
                    }
                    val remainingMin = end?.let { Duration.between(nowTime, it).toMinutes().coerceAtLeast(1) }
                    if (remainingMin != null) "Идёт пара • ещё $remainingMin мин" else "Идёт пара"
                }
                nextLesson != null -> {
                    val start = parseTimeOrNull(nextLesson.startTime)
                    val untilMin = start?.let { Duration.between(nowTime, it).toMinutes().coerceAtLeast(0) }
                    if (start != null && untilMin in 0L..(12L * 60L)) {
                        countdownTargetMs = ZonedDateTime.of(todayDate, start, now.zone).toInstant().toEpochMilli()
                        countdownFmt = "через %s"
                    }
                    formatCountdown(untilMin)
                }
                else -> "Пары на сегодня"
            }

            val displayLessons = buildList {
                if (currentLesson != null) add(currentLesson)
                addAll(upcomingToday)
            }

            return WidgetTimelineState.Ready(
                groupName = groupName,
                dayTitle = "Сегодня, ${day.dayName.lowercase(russianLocale)}",
                dateLabel = formatDate(day.dateIso),
                weekLabel = formatWeekLabel(week),
                isToday = true,
                dayOffset = 0,
                canGoPrev = false,
                canGoNext = maxOffset > 0,
                statusText = statusText,
                countdownTargetEpochMillis = countdownTargetMs,
                countdownFormat = countdownFmt,
                currentLesson = currentLesson,
                nextLesson = nextLesson,
                displayLessons = displayLessons,
                feedItems = buildFeedItems(displayLessons, currentLesson),
                nextBoundaryEpochMillis = computeNextBoundary(todayDate, todayLessons, now),
                updatedAtLabel = formatUpdated(week.updatedAtEpochMillis, now.zone),
            )
        }

        if (nextStudyPair != null) {
            val (nextDay, week) = nextStudyPair
            val nextDate = parseDateOrNull(nextDay.dateIso)
            val isTomorrow = nextDate == todayDate.plusDays(1)
            val sortedLessons = filterLessons(nextDay.lessons, hidePe, hiddenDisciplines)
                .sortedBy { parseTimeOrNull(it.startTime) ?: LocalTime.MAX }

            val firstNext = sortedLessons.firstOrNull()
            var countdownTargetMs: Long? = null
            var countdownFmt: String? = null
            if (isTomorrow && nextDate != null && firstNext != null) {
                val start = parseTimeOrNull(firstNext.startTime)
                if (start != null) {
                    val startZdt = ZonedDateTime.of(nextDate, start, now.zone)
                    val untilMin = Duration.between(now, startZdt).toMinutes()
                    if (untilMin in 1..(12 * 60)) {
                        countdownTargetMs = startZdt.toInstant().toEpochMilli()
                        countdownFmt = "через %s"
                    }
                }
            }

            return WidgetTimelineState.Ready(
                groupName = groupName,
                dayTitle = formatDayHeading(nextDate, todayDate, nextDay.dayName),
                dateLabel = formatDate(nextDay.dateIso),
                weekLabel = formatWeekLabel(week),
                isToday = false,
                dayOffset = 0,
                canGoPrev = false,
                canGoNext = maxOffset > 0,
                statusText = if (isTomorrow) "Пары завтра" else "Ближайший учебный день",
                countdownTargetEpochMillis = countdownTargetMs,
                countdownFormat = countdownFmt,
                currentLesson = null,
                nextLesson = firstNext,
                displayLessons = sortedLessons,
                feedItems = buildFeedItems(sortedLessons, currentLesson = null),
                nextBoundaryEpochMillis = nextMidnightEpochMillis(now),
                updatedAtLabel = formatUpdated(week.updatedAtEpochMillis, now.zone),
            )
        }

        return WidgetTimelineState.Empty(
            groupName = groupName,
            title = "Пар нет",
            subtitle = "На ближайшие дни занятия не найдены",
            dayTitle = "Сегодня",
            dateLabel = formatDate(todayDate.toString()),
            weekLabel = formatWeekLabel(currentWeek),
            dayOffset = 0,
            canGoPrev = false,
            canGoNext = maxOffset > 0,
        )
    }

    fun buildFeedItems(
        lessons: List<Lesson>,
        currentLesson: Lesson?,
    ): List<WidgetFeedItem> = buildList {
        lessons.forEachIndexed { idx, lesson ->
            add(WidgetFeedItem.LessonItem(lesson = lesson, isCurrent = lesson == currentLesson))
            if (idx < lessons.lastIndex) {
                val currentEnd = parseTimeOrNull(lesson.endTime)
                val nextStart = parseTimeOrNull(lessons[idx + 1].startTime)
                if (currentEnd != null && nextStart != null) {
                    val gapMin = Duration.between(currentEnd, nextStart).toMinutes()
                    if (gapMin >= MIN_WINDOW_MINUTES) {
                        add(
                            WidgetFeedItem.BreakItem(
                                id = "window_${lesson.slotNumber}_${lessons[idx + 1].slotNumber}_$idx",
                                label = formatWindowLabel(gapMin),
                                isWindow = true,
                            )
                        )
                    }
                }
            }
        }
    }

    private fun formatWindowLabel(minutes: Long): String {
        return if (minutes < 60) {
            "окно $minutes мин"
        } else {
            val h = minutes / 60
            val m = minutes % 60
            if (m == 0L) "окно $h ч" else "окно $h ч $m мин"
        }
    }

    fun computeNextBoundary(
        date: LocalDate,
        lessons: List<Lesson>,
        now: ZonedDateTime,
    ): Long {
        val candidates = lessons.flatMap { lesson ->
            listOfNotNull(
                parseTimeOrNull(lesson.startTime),
                parseTimeOrNull(lesson.endTime),
            )
        }.map { time -> ZonedDateTime.of(date, time, now.zone) }
            .filter { it.isAfter(now) }
            .sorted()

        return (candidates.firstOrNull() ?: ZonedDateTime.of(date.plusDays(1), LocalTime.of(0, 1), now.zone))
            .toInstant()
            .toEpochMilli()
    }

    private fun formatDayHeading(targetDate: LocalDate?, todayDate: LocalDate, dayName: String): String {
        val lowerName = dayName.lowercase(russianLocale)
        return when (targetDate) {
            todayDate -> "Сегодня, $lowerName"
            todayDate.plusDays(1) -> "Завтра, $lowerName"
            else -> dayName
        }
    }

    private fun pluralLessons(count: Int): String = when {
        count % 100 in 11..14 -> "пар"
        count % 10 == 1 -> "пара"
        count % 10 in 2..4 -> "пары"
        else -> "пар"
    }

    private fun nextMidnightEpochMillis(now: ZonedDateTime): Long =
        ZonedDateTime.of(now.toLocalDate().plusDays(1), LocalTime.of(0, 1), now.zone)
            .toInstant()
            .toEpochMilli()

    private fun formatCountdown(minutes: Long?): String {
        if (minutes == null) return "Скоро"
        return when {
            minutes < 1 -> "Начинается сейчас"
            minutes < 60 -> "Через $minutes мин"
            else -> {
                val h = minutes / 60
                val m = minutes % 60
                if (m == 0L) "Через $h ч" else "Через $h ч $m мин"
            }
        }
    }

    private fun formatWeekLabel(week: WeekSchedule): String {
        val typeShort = when {
            week.weekTypeName.contains("нечет", ignoreCase = true) -> "нечёт."
            week.weekTypeName.contains("чет", ignoreCase = true) -> "чёт."
            else -> week.weekTypeName
        }
        return if (typeShort.isBlank()) {
            "${week.weekNumber} нед."
        } else {
            "${week.weekNumber} нед. ($typeShort)"
        }
    }

    private fun formatDate(dateIso: String): String =
        parseDateOrNull(dateIso)?.format(dateDisplayFormatter) ?: dateIso

    private fun formatUpdated(epochMillis: Long, zone: ZoneId): String {
        if (epochMillis <= 0L) return ""
        val zdt = ZonedDateTime.ofInstant(Instant.ofEpochMilli(epochMillis), zone)
        return zdt.format(updatedFormatter)
    }

    fun mondayOfWeek(date: LocalDate): LocalDate =
        date.minusDays((date.dayOfWeek.value - DayOfWeek.MONDAY.value).toLong())

    private fun parseDateOrNull(iso: String): LocalDate? =
        runCatching { LocalDate.parse(iso) }.getOrNull()

    private fun parseTimeOrNull(hhmm: String): LocalTime? =
        runCatching { LocalTime.parse(hhmm) }.getOrNull()
}
