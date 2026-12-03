package com.samgtu.widget.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samgtu.widget.domain.logic.WidgetTimelineState
import com.samgtu.widget.domain.model.Lesson
import com.samgtu.widget.domain.model.LessonType
import com.samgtu.widget.domain.model.SamgtuBuildings
import com.samgtu.widget.domain.model.WidgetAccentPreset
import com.samgtu.widget.domain.model.WidgetAppearanceConfig
import com.samgtu.widget.domain.model.WidgetCornerStyle
import com.samgtu.widget.domain.model.WidgetThemePreset
import com.samgtu.widget.widget.WidgetPaletteResolver
import kotlin.math.roundToInt

private enum class WallpaperSample(val title: String, val colors: List<Color>) {
    DARK("Тёмные", listOf(Color(0xFF0F172A), Color(0xFF1E1B4B), Color(0xFF312E81))),
    LIGHT("Светлые", listOf(Color(0xFFE0F2FE), Color(0xFFFDF2F8), Color(0xFFFEF3C7))),
    VIBRANT("Яркие", listOf(Color(0xFFEC4899), Color(0xFF8B5CF6), Color(0xFF06B6D4))),
    CONTRAST("Пёстрые", listOf(Color(0xFF111827), Color(0xFFF59E0B), Color(0xFF10B981))),
}

@Composable
fun DesignSettingsDialog(
    config: WidgetAppearanceConfig,
    timeline: WidgetTimelineState,
    onUpdateConfig: (WidgetAppearanceConfig) -> Unit,
    onResetDefaults: () -> Unit,
    onDismiss: () -> Unit,
) {
    var wallpaper by remember { mutableStateOf(WallpaperSample.DARK) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Дизайн виджета")
                TextButton(onClick = onResetDefaults) {
                    Text("Сброс")
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                WallpaperPreviewSection(
                    config = config,
                    timeline = timeline,
                    wallpaper = wallpaper,
                    onSelectWallpaper = { wallpaper = it },
                )

                HorizontalDivider()

                Text("Стиль под обои", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(WidgetThemePreset.entries) { preset ->
                        FilterChip(
                            selected = config.themePreset == preset,
                            onClick = { onUpdateConfig(config.copy(themePreset = preset)) },
                            label = { Text(preset.title) },
                        )
                    }
                }

                if (config.themePreset != WidgetThemePreset.CARDS_ONLY) {
                    SliderRow(
                        label = "Прозрачность фона",
                        value = config.backgroundOpacity,
                        valueRange = 0f..1f,
                        onValueChange = { onUpdateConfig(config.copy(backgroundOpacity = it)) },
                    )
                }

                SliderRow(
                    label = "Прозрачность карточек",
                    value = config.cardOpacity,
                    valueRange = 0.2f..1f,
                    onValueChange = { onUpdateConfig(config.copy(cardOpacity = it)) },
                )

                Text("Акцентный цвет", style = MaterialTheme.typography.labelLarge)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    items(WidgetAccentPreset.entries) { accent ->
                        val selected = config.accentPreset == accent
                        if (accent == WidgetAccentPreset.WALLPAPER) {
                            FilterChip(
                                selected = selected,
                                onClick = { onUpdateConfig(config.copy(accentPreset = accent)) },
                                label = { Text(accent.title) },
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(accent.colorArgb))
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.4f),
                                        shape = CircleShape,
                                    )
                                    .clickable { onUpdateConfig(config.copy(accentPreset = accent)) },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = accent.title,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                Text("Скругление углов", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WidgetCornerStyle.entries.forEach { corner ->
                        FilterChip(
                            selected = config.cornerStyle == corner,
                            onClick = { onUpdateConfig(config.copy(cornerStyle = corner)) },
                            label = { Text(corner.title) },
                        )
                    }
                }

                SwitchRow(
                    title = "Цветная полоска типа пары",
                    subtitle = "Лекция / практика / лаба слева от времени",
                    checked = config.showTypeStrip,
                    onCheckedChange = { onUpdateConfig(config.copy(showTypeStrip = it)) },
                )
                SwitchRow(
                    title = "Компактный режим",
                    subtitle = "Меньше отступы, больше пар на экране",
                    checked = config.compactMode,
                    onCheckedChange = { onUpdateConfig(config.copy(compactMode = it)) },
                )
                SwitchRow(
                    title = "Показывать адрес корпуса",
                    subtitle = "Улица рядом с номером корпуса в виджете",
                    checked = config.showFullAddress,
                    onCheckedChange = { onUpdateConfig(config.copy(showFullAddress = it)) },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Готово")
            }
        },
    )
}

@Composable
private fun WallpaperPreviewSection(
    config: WidgetAppearanceConfig,
    timeline: WidgetTimelineState,
    wallpaper: WallpaperSample,
    onSelectWallpaper: (WallpaperSample) -> Unit,
) {
    val context = LocalContext.current
    val palette = remember(config, context) {
        WidgetPaletteResolver.resolve(context, config)
    }

    val sampleLessons = remember(timeline) {
        val fromState = (timeline as? WidgetTimelineState.Ready)?.displayLessons.orEmpty().take(2)
        if (fromState.isNotEmpty()) {
            fromState
        } else {
            listOf(
                Lesson(2, "09:45", "11:20", "Высшая математика", LessonType.LECTURE, "402", "1", ""),
                Lesson(3, "11:50", "13:25", "Программирование С#", LessonType.LAB, "515", "12", ""),
            )
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.linearGradient(wallpaper.colors))
                .padding(12.dp),
        ) {
            val containerShape = RoundedCornerShape(config.cornerStyle.containerDp.dp)
            val cardShape = RoundedCornerShape(config.cornerStyle.cardDp.dp)
            val padH = if (config.compactMode) 8.dp else 10.dp
            val padV = if (config.compactMode) 6.dp else 8.dp

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(containerShape)
                    .background(Color(palette.containerBg))
                    .padding(horizontal = padH, vertical = padV),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = (timeline as? WidgetTimelineState.Ready)?.let { "${it.dayTitle} • ${it.dateLabel}" }
                            ?: "Сегодня, четверг • 3 дек",
                        color = Color(palette.accent),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "↻ 20:35",
                        color = Color(palette.secondaryText),
                        fontSize = 11.sp,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = (timeline as? WidgetTimelineState.Ready)?.weekLabel ?: "14 нед. (чёт.)",
                        color = Color(palette.secondaryText),
                        fontSize = 10.sp,
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(palette.pillBg))
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = "через 14:25",
                            color = Color(palette.pillText),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                sampleLessons.forEachIndexed { idx, lesson ->
                    val isCurrent = idx == 0 && (timeline as? WidgetTimelineState.Ready)?.currentLesson != null
                    val bgColor = if (isCurrent) palette.currentCardBg else palette.cardBg
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(cardShape)
                            .background(Color(bgColor))
                            .padding(horizontal = 8.dp, vertical = if (config.compactMode) 4.dp else 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (config.showTypeStrip) {
                            val strip = if (isCurrent) palette.accent else palette.lessonTypeColor(lesson.lessonType)
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(if (config.compactMode) 22.dp else 24.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Color(strip)),
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                        Column(modifier = Modifier.width(40.dp)) {
                            Text(
                                text = lesson.startTime,
                                color = Color(palette.primaryText),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = lesson.endTime,
                                color = Color(palette.secondaryText),
                                fontSize = 10.sp,
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = lesson.discipline,
                                color = Color(palette.primaryText),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = SamgtuBuildings.formatLocation(
                                    lesson = lesson,
                                    compact = true,
                                    includeAddress = config.showFullAddress,
                                ),
                                color = Color(palette.secondaryText),
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(WallpaperSample.entries) { sample ->
                FilterChip(
                    selected = wallpaper == sample,
                    onClick = { onSelectWallpaper(sample) },
                    label = { Text("Обои: ${sample.title}") },
                )
            }
        }
    }
}

@Composable
private fun SliderRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "${(value * 100).roundToInt()}%",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
        )
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
