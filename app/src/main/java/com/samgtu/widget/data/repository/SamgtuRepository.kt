package com.samgtu.widget.data.repository

import com.samgtu.widget.data.local.CachedScheduleState
import com.samgtu.widget.data.local.SchedulePreferencesStore
import com.samgtu.widget.data.parser.SamgtuHtmlAndJsonParser
import com.samgtu.widget.data.remote.SamgtuRemoteDataSource
import com.samgtu.widget.domain.logic.LessonTimelineCalculator
import com.samgtu.widget.domain.logic.SAMARA_ZONE
import com.samgtu.widget.domain.model.Faculty
import com.samgtu.widget.domain.model.StudentGroup
import com.samgtu.widget.domain.model.WidgetAppearanceConfig
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class SamgtuRepository(
    private val remote: SamgtuRemoteDataSource,
    private val store: SchedulePreferencesStore,
) {
    val cachedStateFlow: Flow<CachedScheduleState> = store.stateFlow

    suspend fun getSnapshot(): CachedScheduleState = store.getSnapshot()

    suspend fun fetchFaculties(): List<Faculty> {
        val html = remote.fetchSchedulePageHtml()
        return SamgtuHtmlAndJsonParser.parseFaculties(html)
    }

    suspend fun fetchGroups(facultyId: Int, course: Int): List<StudentGroup> {
        val json = remote.fetchGroupsJson(facultyId, course)
        return SamgtuHtmlAndJsonParser.parseGroups(json, facultyId, course)
            .sortedBy { it.name }
    }

    suspend fun selectGroup(group: StudentGroup) {
        store.saveSelectedGroup(group)
    }

    suspend fun setHidePe(hide: Boolean) {
        store.setHidePe(hide)
    }

    suspend fun toggleHiddenDiscipline(discipline: String) {
        store.toggleHiddenDiscipline(discipline)
    }

    suspend fun updateAppearance(config: WidgetAppearanceConfig) {
        store.saveAppearance(config)
    }

    suspend fun refreshSchedule(): Result<CachedScheduleState> = runCatching {
        val snapshot = store.getSnapshot()
        val group = snapshot.selectedGroup
            ?: throw IllegalStateException("Группа не выбрана")

        val today = LocalDate.now(SAMARA_ZONE)
        val currentMonday = LessonTimelineCalculator.mondayOfWeek(today)
        val nextMonday = currentMonday.plusWeeks(1)

        val currentWeekNumber = runCatching {
            val html = remote.fetchSchedulePageHtml()
            SamgtuHtmlAndJsonParser.parseCurrentWeek(html)
        }.getOrNull() ?: SamgtuHtmlAndJsonParser.calculateAcademicWeekFallback(today)

        val nowMs = System.currentTimeMillis()
        val currentRaw = remote.fetchScheduleJson(group.id, currentWeekNumber)
        val currentWeek = SamgtuHtmlAndJsonParser.parseWeekSchedule(
            rawResponse = currentRaw,
            groupId = group.id,
            groupName = group.name,
            weekNumber = currentWeekNumber,
            weekMonday = currentMonday,
            updatedAtEpochMillis = nowMs,
        )

        val nextWeek = runCatching {
            val nextRaw = remote.fetchScheduleJson(group.id, currentWeekNumber + 1)
            SamgtuHtmlAndJsonParser.parseWeekSchedule(
                rawResponse = nextRaw,
                groupId = group.id,
                groupName = group.name,
                weekNumber = currentWeekNumber + 1,
                weekMonday = nextMonday,
                updatedAtEpochMillis = nowMs,
            )
        }.getOrNull()

        store.saveSchedules(
            weekNumber = currentWeekNumber,
            currentWeek = currentWeek,
            nextWeek = nextWeek,
            syncEpochMillis = nowMs,
        )
        store.getSnapshot()
    }.onFailure { err ->
        store.saveError(err.message ?: "Ошибка загрузки расписания")
    }
}
