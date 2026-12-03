package com.samgtu.widget.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.samgtu.widget.domain.logic.LessonTimelineCalculator
import com.samgtu.widget.domain.logic.WidgetFeedItem
import com.samgtu.widget.domain.logic.WidgetTimelineState
import com.samgtu.widget.domain.model.DaySchedule
import com.samgtu.widget.domain.model.Faculty
import com.samgtu.widget.domain.model.Lesson
import com.samgtu.widget.domain.model.SamgtuBuildings
import com.samgtu.widget.domain.model.StudentGroup
import com.samgtu.widget.domain.model.WidgetAppearanceConfig

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    state: MainUiState,
    snackbarHostState: SnackbarHostState,
    onRefresh: () -> Unit,
    onOpenGroupPicker: () -> Unit,
    onCloseGroupPicker: () -> Unit,
    onSelectFaculty: (Faculty) -> Unit,
    onSelectCourse: (Int) -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectGroup: (StudentGroup) -> Unit,
    onSelectManualGroup: (String, String) -> Unit,
    onToggleWeek: (Boolean) -> Unit,
    onPinWidget: () -> Unit,
    onOpenFilterDialog: () -> Unit,
    onCloseFilterDialog: () -> Unit,
    onToggleHidePe: (Boolean) -> Unit,
    onToggleHiddenDiscipline: (String) -> Unit,
    onOpenDesignDialog: () -> Unit,
    onCloseDesignDialog: () -> Unit,
    onUpdateAppearance: (WidgetAppearanceConfig) -> Unit,
    onResetAppearance: () -> Unit,
    onOpenBuildingMap: (String) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "СамГТУ Расписание",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = state.selectedGroup?.name ?: "Группа не выбрана",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onOpenDesignDialog) {
                        Icon(Icons.Default.Palette, contentDescription = "Дизайн виджета")
                    }
                    IconButton(onClick = onOpenFilterDialog) {
                        Icon(Icons.Default.FilterList, contentDescription = "Фильтр предметов")
                    }
                    IconButton(onClick = onOpenGroupPicker) {
                        Icon(Icons.Default.Group, contentDescription = "Выбрать группу")
                    }
                    IconButton(
                        onClick = onRefresh,
                        enabled = state.selectedGroup != null && !state.isRefreshing,
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Обновить")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (state.isRefreshing) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (state.selectedGroup == null) {
                EmptyWelcomeCard(
                    onPickGroup = onOpenGroupPicker,
                    modifier = Modifier.padding(16.dp),
                )
            } else {
                val displayedWeek = if (state.showNextWeek) state.nextWeek else state.currentWeek

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        ActionBarRow(
                            onOpenDesignDialog = onOpenDesignDialog,
                            onPinWidget = onPinWidget,
                        )
                    }

                    item {
                        WidgetPreviewCard(
                            timeline = state.timeline,
                            onOpenBuildingMap = onOpenBuildingMap,
                        )
                    }

                    item {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = !state.showNextWeek,
                                onClick = { onToggleWeek(false) },
                                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            ) {
                                Text(
                                    text = state.currentWeek?.let { "${it.weekNumber} нед. (текущая)" }
                                        ?: "Текущая неделя",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            SegmentedButton(
                                selected = state.showNextWeek,
                                onClick = { onToggleWeek(true) },
                                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            ) {
                                Text(
                                    text = state.nextWeek?.let { "${it.weekNumber} нед. (след.)" }
                                        ?: "Следующая неделя",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    if (!state.lastError.isNullOrBlank()) {
                        item {
                            Text(
                                text = "Последняя ошибка сети: ${state.lastError}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }

                    val daysWithLessons = displayedWeek?.days.orEmpty().filter { it.lessons.isNotEmpty() }
                    if (daysWithLessons.isEmpty()) {
                        item {
                            Text(
                                text = "На выбранной неделе пары отсутствуют или расписание ещё не загружено.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        items(daysWithLessons, key = { "${displayedWeek?.weekNumber}_${it.dayNumber}" }) { day ->
                            DayCard(
                                day = day,
                                hidePe = state.filterDialog.hidePe,
                                hiddenDisciplines = state.filterDialog.hiddenDisciplines,
                                onOpenBuildingMap = onOpenBuildingMap,
                            )
                        }
                    }
                }
            }
        }
    }

    if (state.picker.isVisible) {
        GroupPickerDialog(
            state = state.picker,
            onDismiss = onCloseGroupPicker,
            onSelectFaculty = onSelectFaculty,
            onSelectCourse = onSelectCourse,
            onSearchChange = onSearchChange,
            onSelectGroup = onSelectGroup,
            onSelectManualGroup = onSelectManualGroup,
        )
    }

    if (state.filterDialog.isVisible) {
        LessonFilterDialog(
            state = state.filterDialog,
            onDismiss = onCloseFilterDialog,
            onToggleHidePe = onToggleHidePe,
            onToggleDiscipline = onToggleHiddenDiscipline,
        )
    }

    if (state.isDesignDialogVisible) {
        DesignSettingsDialog(
            config = state.appearance,
            timeline = state.timeline,
            onUpdateConfig = onUpdateAppearance,
            onResetDefaults = onResetAppearance,
            onDismiss = onCloseDesignDialog,
        )
    }
}

@Composable
private fun EmptyWelcomeCard(
    onPickGroup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Выберите учебную группу СамГТУ",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Приложение само скачает расписание с samgtu.ru, сохранит его в офлайн-кеш и будет показывать ближайшие пары в виджете на рабочем столе.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onPickGroup) {
                Icon(Icons.Default.Group, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Выбрать группу")
            }
        }
    }
}

@Composable
private fun ActionBarRow(
    onOpenDesignDialog: () -> Unit,
    onPinWidget: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedButton(
            onClick = onOpenDesignDialog,
            modifier = Modifier.weight(1f),
        ) {
            Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Дизайн", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Button(
            onClick = onPinWidget,
            modifier = Modifier.weight(1f),
        ) {
            Icon(Icons.AutoMirrored.Filled.AddToHomeScreen, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("На рабочий стол", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun WidgetPreviewCard(
    timeline: WidgetTimelineState,
    onOpenBuildingMap: (String) -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Предпросмотр виджета",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )

            when (timeline) {
                WidgetTimelineState.NotConfigured -> {
                    Text("Группа ещё не выбрана", style = MaterialTheme.typography.bodyMedium)
                }
                is WidgetTimelineState.Empty -> {
                    Text(timeline.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(timeline.subtitle, style = MaterialTheme.typography.bodySmall)
                }
                is WidgetTimelineState.Ready -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${timeline.dayTitle} • ${timeline.dateLabel}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = MaterialTheme.shapes.small,
                        ) {
                            Text(
                                text = timeline.statusText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }

                    timeline.feedItems.forEach { item ->
                        when (item) {
                            is WidgetFeedItem.LessonItem -> LessonItemRow(
                                lesson = item.lesson,
                                highlighted = item.isCurrent,
                                hiddenByFilter = false,
                                onOpenBuildingMap = onOpenBuildingMap,
                            )
                            is WidgetFeedItem.BreakItem -> Text(
                                text = "— ${item.label} —",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (item.isWindow) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCard(
    day: DaySchedule,
    hidePe: Boolean,
    hiddenDisciplines: Set<String>,
    onOpenBuildingMap: (String) -> Unit,
) {
    val visibleSet = remember(day.lessons, hidePe, hiddenDisciplines) {
        LessonTimelineCalculator.filterLessons(day.lessons, hidePe, hiddenDisciplines).toSet()
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "${day.dayName} • ${day.dateIso}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            day.lessons.forEach { lesson ->
                LessonItemRow(
                    lesson = lesson,
                    highlighted = false,
                    hiddenByFilter = lesson !in visibleSet,
                    onOpenBuildingMap = onOpenBuildingMap,
                )
            }
        }
    }
}

@Composable
private fun LessonItemRow(
    lesson: Lesson,
    highlighted: Boolean,
    hiddenByFilter: Boolean,
    onOpenBuildingMap: (String) -> Unit,
) {
    val bg = when {
        highlighted -> MaterialTheme.colorScheme.primaryContainer
        hiddenByFilter -> MaterialTheme.colorScheme.surfaceContainerLowest
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val hasMap = SamgtuBuildings.geoUri(lesson.building) != null

    Surface(
        color = bg,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (hasMap) Modifier.clickable { onOpenBuildingMap(lesson.building) } else Modifier
            ),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.width(54.dp)) {
                Text(
                    text = lesson.startTime,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = lesson.endTime,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (hiddenByFilter) "${lesson.discipline} (скрыто)" else lesson.discipline,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    textDecoration = if (hiddenByFilter) TextDecoration.LineThrough else TextDecoration.None,
                    color = if (hiddenByFilter) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = SamgtuBuildings.formatLocation(lesson, compact = false),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (hasMap) {
                Icon(
                    imageVector = Icons.Default.Place,
                    contentDescription = "Открыть корпус на карте",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun LessonFilterDialog(
    state: FilterDialogState,
    onDismiss: () -> Unit,
    onToggleHidePe: (Boolean) -> Unit,
    onToggleDiscipline: (String) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Фильтр пар в виджете") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleHidePe(!state.hidePe) },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Скрывать физкультуру",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            text = "Убирает элективы по физре из виджета и расчёта окон",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = state.hidePe,
                        onCheckedChange = onToggleHidePe,
                    )
                }

                HorizontalDivider()

                Text(
                    text = "Скрыть отдельные дисциплины:",
                    style = MaterialTheme.typography.labelLarge,
                )

                if (state.availableDisciplines.isEmpty()) {
                    Text(
                        text = "Сначала загрузите расписание группы",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp),
                    ) {
                        items(state.availableDisciplines, key = { it }) { discipline ->
                            val isHidden = discipline in state.hiddenDisciplines
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleDiscipline(discipline) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = isHidden,
                                    onCheckedChange = { onToggleDiscipline(discipline) },
                                )
                                Text(
                                    text = discipline,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Готово")
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GroupPickerDialog(
    state: GroupPickerState,
    onDismiss: () -> Unit,
    onSelectFaculty: (Faculty) -> Unit,
    onSelectCourse: (Int) -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectGroup: (StudentGroup) -> Unit,
    onSelectManualGroup: (String, String) -> Unit,
) {
    var facultyExpanded by remember { mutableStateOf(false) }
    var showManualMode by remember { mutableStateOf(false) }
    var manualId by remember { mutableStateOf("") }
    var manualName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Выбор группы")
                TextButton(onClick = { showManualMode = !showManualMode }) {
                    Text(if (showManualMode) "Из списка" else "По ID")
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (showManualMode) {
                    OutlinedTextField(
                        value = manualId,
                        onValueChange = { manualId = it },
                        label = { Text("GroupID с samgtu.ru") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = manualName,
                        onValueChange = { manualName = it },
                        label = { Text("Название (необязательно)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = { onSelectManualGroup(manualId, manualName) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Сохранить")
                    }
                } else {
                    if (state.isLoadingFaculties) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    } else {
                        ExposedDropdownMenuBox(
                            expanded = facultyExpanded,
                            onExpandedChange = { facultyExpanded = !facultyExpanded },
                        ) {
                            OutlinedTextField(
                                value = state.selectedFaculty?.name ?: "Выберите факультет",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Факультет") },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = facultyExpanded)
                                },
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth(),
                            )
                            ExposedDropdownMenu(
                                expanded = facultyExpanded,
                                onDismissRequest = { facultyExpanded = false },
                            ) {
                                state.faculties.forEach { faculty ->
                                    DropdownMenuItem(
                                        text = { Text(faculty.name) },
                                        onClick = {
                                            facultyExpanded = false
                                            onSelectFaculty(faculty)
                                        },
                                    )
                                }
                            }
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items((1..6).toList()) { course ->
                            FilterChip(
                                selected = state.selectedCourse == course,
                                onClick = { onSelectCourse(course) },
                                label = { Text("$course курс") },
                            )
                        }
                    }

                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = onSearchChange,
                        label = { Text("Поиск группы") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    if (!state.error.isNullOrBlank()) {
                        Text(
                            text = state.error,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }

                    if (state.isLoadingGroups) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 220.dp),
                        ) {
                            items(state.filteredGroups, key = { it.id }) { group ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectGroup(group) }
                                        .padding(vertical = 10.dp, horizontal = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = group.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                    AssistChip(
                                        onClick = { onSelectGroup(group) },
                                        label = { Text("Выбрать") },
                                    )
                                }
                                HorizontalDivider()
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Закрыть")
            }
        },
    )
}
