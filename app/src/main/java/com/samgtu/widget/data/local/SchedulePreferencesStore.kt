package com.samgtu.widget.data.local

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.samgtu.widget.domain.model.StudentGroup
import com.samgtu.widget.domain.model.WeekSchedule
import com.samgtu.widget.domain.model.WidgetAppearanceConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.scheduleDataStore: DataStore<Preferences> by preferencesDataStore(name = "samgtu_schedule_cache")

@Immutable
data class CachedScheduleState(
    val selectedGroup: StudentGroup? = null,
    val currentWeekNumber: Int? = null,
    val currentWeek: WeekSchedule? = null,
    val nextWeek: WeekSchedule? = null,
    val lastSyncEpochMillis: Long = 0L,
    val lastError: String? = null,
    val hidePe: Boolean = false,
    val hiddenDisciplines: Set<String> = emptySet(),
    val appearance: WidgetAppearanceConfig = WidgetAppearanceConfig(),
)

class SchedulePreferencesStore(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val GROUP_ID = intPreferencesKey("group_id")
        val GROUP_NAME = stringPreferencesKey("group_name")
        val FACULTY_ID = intPreferencesKey("faculty_id")
        val COURSE = intPreferencesKey("course")
        val CURRENT_WEEK_NUM = intPreferencesKey("current_week_num")
        val CURRENT_WEEK_JSON = stringPreferencesKey("current_week_json")
        val NEXT_WEEK_JSON = stringPreferencesKey("next_week_json")
        val LAST_SYNC_MS = longPreferencesKey("last_sync_ms")
        val LAST_ERROR = stringPreferencesKey("last_error")
        val HIDE_PE = booleanPreferencesKey("hide_pe")
        val HIDDEN_DISCIPLINES = stringSetPreferencesKey("hidden_disciplines")
        val APPEARANCE_JSON = stringPreferencesKey("appearance_json")
    }

    val stateFlow: Flow<CachedScheduleState> = context.scheduleDataStore.data.map { prefs ->
        val groupId = prefs[Keys.GROUP_ID]
        val groupName = prefs[Keys.GROUP_NAME]
        val group = if (groupId != null && !groupName.isNullOrBlank()) {
            StudentGroup(
                id = groupId,
                name = groupName,
                facultyId = prefs[Keys.FACULTY_ID] ?: 0,
                course = prefs[Keys.COURSE] ?: 1,
            )
        } else {
            null
        }

        CachedScheduleState(
            selectedGroup = group,
            currentWeekNumber = prefs[Keys.CURRENT_WEEK_NUM],
            currentWeek = prefs[Keys.CURRENT_WEEK_JSON]?.let { decodeWeek(it) },
            nextWeek = prefs[Keys.NEXT_WEEK_JSON]?.let { decodeWeek(it) },
            lastSyncEpochMillis = prefs[Keys.LAST_SYNC_MS] ?: 0L,
            lastError = prefs[Keys.LAST_ERROR],
            hidePe = prefs[Keys.HIDE_PE] ?: false,
            hiddenDisciplines = prefs[Keys.HIDDEN_DISCIPLINES] ?: emptySet(),
            appearance = prefs[Keys.APPEARANCE_JSON]?.let { decodeAppearance(it) } ?: WidgetAppearanceConfig(),
        )
    }

    suspend fun getSnapshot(): CachedScheduleState = stateFlow.first()

    suspend fun saveSelectedGroup(group: StudentGroup) {
        context.scheduleDataStore.edit { prefs ->
            prefs[Keys.GROUP_ID] = group.id
            prefs[Keys.GROUP_NAME] = group.name
            prefs[Keys.FACULTY_ID] = group.facultyId
            prefs[Keys.COURSE] = group.course
            prefs.remove(Keys.LAST_ERROR)
        }
    }

    suspend fun saveSchedules(
        weekNumber: Int,
        currentWeek: WeekSchedule,
        nextWeek: WeekSchedule?,
        syncEpochMillis: Long,
    ) {
        context.scheduleDataStore.edit { prefs ->
            prefs[Keys.CURRENT_WEEK_NUM] = weekNumber
            prefs[Keys.CURRENT_WEEK_JSON] = json.encodeToString(currentWeek)
            if (nextWeek != null) {
                prefs[Keys.NEXT_WEEK_JSON] = json.encodeToString(nextWeek)
            } else {
                prefs.remove(Keys.NEXT_WEEK_JSON)
            }
            prefs[Keys.LAST_SYNC_MS] = syncEpochMillis
            prefs.remove(Keys.LAST_ERROR)
        }
    }

    suspend fun saveError(error: String) {
        context.scheduleDataStore.edit { prefs ->
            prefs[Keys.LAST_ERROR] = error
        }
    }

    suspend fun setHidePe(hide: Boolean) {
        context.scheduleDataStore.edit { prefs ->
            prefs[Keys.HIDE_PE] = hide
        }
    }

    suspend fun toggleHiddenDiscipline(discipline: String) {
        context.scheduleDataStore.edit { prefs ->
            val current = prefs[Keys.HIDDEN_DISCIPLINES] ?: emptySet()
            prefs[Keys.HIDDEN_DISCIPLINES] = if (discipline in current) {
                current - discipline
            } else {
                current + discipline
            }
        }
    }

    suspend fun saveAppearance(config: WidgetAppearanceConfig) {
        context.scheduleDataStore.edit { prefs ->
            prefs[Keys.APPEARANCE_JSON] = json.encodeToString(config)
        }
    }

    private fun decodeWeek(raw: String): WeekSchedule? =
        runCatching { json.decodeFromString<WeekSchedule>(raw) }.getOrNull()

    private fun decodeAppearance(raw: String): WidgetAppearanceConfig? =
        runCatching { json.decodeFromString<WidgetAppearanceConfig>(raw) }.getOrNull()
}
