package com.samgtu.widget.domain.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Immutable
@Serializable
enum class WidgetThemePreset(val title: String, val subtitle: String) {
    AUTO_MATERIAL_YOU("Авто (обои)", "Цвета системы / Material You"),
    DARK_GLASS("Тёмное стекло", "Для ярких и пёстрых обоев"),
    LIGHT_GLASS("Светлое стекло", "Для светлых и пастельных обоев"),
    AMOLED("AMOLED", "Глубокий чёрный фон"),
    CARDS_ONLY("Без фона", "Только карточки поверх обоев"),
}

@Immutable
@Serializable
enum class WidgetAccentPreset(val title: String, val colorArgb: Long) {
    WALLPAPER("Из обоев", 0L),
    SAMGTU_BLUE("Синий", 0xFF3B82F6),
    EMERALD("Изумруд", 0xFF10B981),
    VIOLET("Фиолетовый", 0xFF8B5CF6),
    AMBER("Янтарный", 0xFFF59E0B),
    CORAL("Коралл", 0xFFF43F5E),
    MONO("Монохром", 0xFF94A3B8),
}

@Immutable
@Serializable
enum class WidgetCornerStyle(
    val title: String,
    val containerDp: Int,
    val cardDp: Int,
) {
    SHARP("Меньше", 12, 6),
    MEDIUM("Средние", 20, 10),
    ROUND("Сильные", 28, 14),
}

@Immutable
@Serializable
data class WidgetAppearanceConfig(
    val themePreset: WidgetThemePreset = WidgetThemePreset.DARK_GLASS,
    val accentPreset: WidgetAccentPreset = WidgetAccentPreset.WALLPAPER,
    val backgroundOpacity: Float = 0.78f,
    val cardOpacity: Float = 0.75f,
    val cornerStyle: WidgetCornerStyle = WidgetCornerStyle.MEDIUM,
    val compactMode: Boolean = false,
    val showFullAddress: Boolean = true,
    val showTypeStrip: Boolean = true,
)
