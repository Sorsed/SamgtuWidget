package com.samgtu.widget.presentation

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.samgtu.widget.data.repository.SamgtuRepository
import com.samgtu.widget.domain.logic.LessonTimelineCalculator
import com.samgtu.widget.domain.logic.WidgetTimelineState
import com.samgtu.widget.domain.model.Faculty
import com.samgtu.widget.domain.model.StudentGroup
import com.samgtu.widget.domain.model.WeekSchedule
import com.samgtu.widget.domain.model.WidgetAppearanceConfig
import com.samgtu.widget.widget.WidgetUpdateCoordinator
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class GroupPickerState(
    val isVisible: Boolean = false,
    val isLoadingFaculties: Boolean = false,
    val isLoadingGroups: Boolean = false,
    val faculties: List<Faculty> = emptyList(),
    val selectedFaculty: Faculty? = null,
    val selectedCourse: Int = 1,
    val groups: List<StudentGroup> = emptyList(),
    val searchQuery: String = "",
    val error: String? = null,
) {
    val filteredGroups: List<StudentGroup>
        get() = if (searchQuery.isBlank()) {
            groups
        } else {
            groups.filter { it.name.contains(searchQuery.trim(), ignoreCase = true) }
        }
}

@Immutable
data class FilterDialogState(
    val isVisible: Boolean = false,
    val hidePe: Boolean = false,
    val hiddenDisciplines: Set<String> = emptySet(),
    val availableDisciplines: List<String> = emptyList(),
)

@Immutable
data class MainUiState(
    val selectedGroup: StudentGroup? = null,
    val currentWeek: WeekSchedule? = null,
    val nextWeek: WeekSchedule? = null,
    val showNextWeek: Boolean = false,
    val timeline: WidgetTimelineState = WidgetTimelineState.NotConfigured,
    val isRefreshing: Boolean = false,
    val lastError: String? = null,
    val picker: GroupPickerState = GroupPickerState(),
    val filterDialog: FilterDialogState = FilterDialogState(),
    val appearance: WidgetAppearanceConfig = WidgetAppearanceConfig(),
    val isDesignDialogVisible: Boolean = false,
)

class MainViewModel(
    private val repository: SamgtuRepository,
    private val appContext: Context,
) : ViewModel() {

    private val pickerState = MutableStateFlow(GroupPickerState())
    private val filterDialogVisible = MutableStateFlow(false)
    private val designDialogVisible = MutableStateFlow(false)
    private val isRefreshing = MutableStateFlow(false)
    private val showNextWeek = MutableStateFlow(false)

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    val uiState: StateFlow<MainUiState> = combine(
        repository.cachedStateFlow,
        pickerState,
        filterDialogVisible,
        designDialogVisible,
        isRefreshing,
        showNextWeek,
    ) { values ->
        val cached = values[0] as com.samgtu.widget.data.local.CachedScheduleState
        val picker = values[1] as GroupPickerState
        val filterVisible = values[2] as Boolean
        val designVisible = values[3] as Boolean
        val refreshing = values[4] as Boolean
        val nextWeekSelected = values[5] as Boolean

        val timeline = LessonTimelineCalculator.compute(
            currentWeek = cached.currentWeek,
            nextWeek = cached.nextWeek,
            groupName = cached.selectedGroup?.name,
            hidePe = cached.hidePe,
            hiddenDisciplines = cached.hiddenDisciplines,
        )
        val allDisciplines = buildList {
            cached.currentWeek?.days?.flatMap { it.lessons }?.mapTo(this) { it.discipline }
            cached.nextWeek?.days?.flatMap { it.lessons }?.mapTo(this) { it.discipline }
        }.distinct().sorted()

        MainUiState(
            selectedGroup = cached.selectedGroup,
            currentWeek = cached.currentWeek,
            nextWeek = cached.nextWeek,
            showNextWeek = nextWeekSelected,
            timeline = timeline,
            isRefreshing = refreshing,
            lastError = cached.lastError,
            picker = picker,
            filterDialog = FilterDialogState(
                isVisible = filterVisible,
                hidePe = cached.hidePe,
                hiddenDisciplines = cached.hiddenDisciplines,
                availableDisciplines = allDisciplines,
            ),
            appearance = cached.appearance,
            isDesignDialogVisible = designVisible,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState(),
    )

    fun refreshSchedule() {
        if (isRefreshing.value) return
        viewModelScope.launch {
            isRefreshing.value = true
            try {
                val res = repository.refreshSchedule()
                WidgetUpdateCoordinator.refreshWidgetAndScheduleBoundary(appContext)
                res.onSuccess {
                    _messages.trySend("Расписание обновлено")
                }.onFailure { err ->
                    _messages.trySend(err.message ?: "Не удалось обновить расписание")
                }
            } finally {
                isRefreshing.value = false
            }
        }
    }

    fun openDesignDialog() {
        designDialogVisible.value = true
    }

    fun closeDesignDialog() {
        designDialogVisible.value = false
    }

    fun updateAppearance(config: WidgetAppearanceConfig) {
        viewModelScope.launch {
            repository.updateAppearance(config)
            WidgetUpdateCoordinator.refreshWidgetAndScheduleBoundary(appContext)
        }
    }

    fun resetAppearance() {
        updateAppearance(WidgetAppearanceConfig())
    }

    fun openFilterDialog() {
        filterDialogVisible.value = true
    }

    fun closeFilterDialog() {
        filterDialogVisible.value = false
    }

    fun setHidePe(hide: Boolean) {
        viewModelScope.launch {
            repository.setHidePe(hide)
            WidgetUpdateCoordinator.refreshWidgetAndScheduleBoundary(appContext)
        }
    }

    fun toggleHiddenDiscipline(discipline: String) {
        viewModelScope.launch {
            repository.toggleHiddenDiscipline(discipline)
            WidgetUpdateCoordinator.refreshWidgetAndScheduleBoundary(appContext)
        }
    }

    fun openGroupPicker() {
        pickerState.update { it.copy(isVisible = true, error = null) }
        if (pickerState.value.faculties.isEmpty()) {
            loadFaculties()
        }
    }

    fun closeGroupPicker() {
        pickerState.update { it.copy(isVisible = false) }
    }

    fun selectFaculty(faculty: Faculty) {
        pickerState.update {
            it.copy(
                selectedFaculty = faculty,
                groups = emptyList(),
                error = null,
            )
        }
        loadGroups(faculty.id, pickerState.value.selectedCourse)
    }

    fun selectCourse(course: Int) {
        val facultyId = pickerState.value.selectedFaculty?.id
        pickerState.update { it.copy(selectedCourse = course, error = null) }
        if (facultyId != null) {
            loadGroups(facultyId, course)
        }
    }

    fun updateGroupSearch(query: String) {
        pickerState.update { it.copy(searchQuery = query) }
    }

    fun selectGroup(group: StudentGroup) {
        viewModelScope.launch {
            repository.selectGroup(group)
            pickerState.update { it.copy(isVisible = false) }
            refreshSchedule()
        }
    }

    fun selectGroupByManualId(groupIdText: String, groupNameText: String) {
        val id = groupIdText.trim().toIntOrNull()
        if (id == null || id <= 0) {
            _messages.trySend("Укажите корректный числовой GroupID")
            return
        }
        val cleanName = groupNameText.trim().ifBlank { "Группа #$id" }
        selectGroup(StudentGroup(id = id, name = cleanName, facultyId = 0, course = 1))
    }

    fun toggleWeekTab(nextWeek: Boolean) {
        showNextWeek.value = nextWeek
    }

    private fun loadFaculties() {
        viewModelScope.launch {
            pickerState.update { it.copy(isLoadingFaculties = true, error = null) }
            runCatching { repository.fetchFaculties() }
                .onSuccess { faculties ->
                    val first = faculties.firstOrNull()
                    pickerState.update {
                        it.copy(
                            isLoadingFaculties = false,
                            faculties = faculties,
                            selectedFaculty = first,
                        )
                    }
                    if (first != null) {
                        loadGroups(first.id, pickerState.value.selectedCourse)
                    }
                }
                .onFailure { err ->
                    pickerState.update {
                        it.copy(
                            isLoadingFaculties = false,
                            error = "Не удалось загрузить факультеты: ${err.message}",
                        )
                    }
                }
        }
    }

    private fun loadGroups(facultyId: Int, course: Int) {
        viewModelScope.launch {
            pickerState.update { it.copy(isLoadingGroups = true, error = null) }
            runCatching { repository.fetchGroups(facultyId, course) }
                .onSuccess { groups ->
                    pickerState.update {
                        it.copy(
                            isLoadingGroups = false,
                            groups = groups,
                        )
                    }
                }
                .onFailure { err ->
                    pickerState.update {
                        it.copy(
                            isLoadingGroups = false,
                            error = "Не удалось загрузить группы: ${err.message}",
                        )
                    }
                }
        }
    }

    class Factory(
        private val repository: SamgtuRepository,
        private val appContext: Context,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository, appContext) as T
        }
    }
}
