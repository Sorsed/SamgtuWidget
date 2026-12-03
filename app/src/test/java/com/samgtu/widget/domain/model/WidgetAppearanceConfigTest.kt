package com.samgtu.widget.domain.model

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class WidgetAppearanceConfigTest {

    @Test
    fun `round trips WidgetAppearanceConfig through json`() {
        val original = WidgetAppearanceConfig(
            themePreset = WidgetThemePreset.CARDS_ONLY,
            accentPreset = WidgetAccentPreset.EMERALD,
            backgroundOpacity = 0.25f,
            cardOpacity = 0.6f,
            cornerStyle = WidgetCornerStyle.ROUND,
            compactMode = true,
            showFullAddress = false,
            showTypeStrip = true,
        )

        val encoded = Json.encodeToString(original)
        val decoded = Json.decodeFromString<WidgetAppearanceConfig>(encoded)
        assertEquals(original, decoded)
    }

    @Test
    fun `formats compact location with and without street address`() {
        val lesson = Lesson(
            slotNumber = 3,
            startTime = "11:50",
            endTime = "13:25",
            discipline = "Программирование С#",
            lessonType = LessonType.LAB,
            auditorium = "515",
            building = "12",
            rawText = "",
        )

        assertEquals(
            "Лаба • ауд. 515 • к. 12 (ул. Циолковского, 1)",
            SamgtuBuildings.formatLocation(lesson, compact = true, includeAddress = true),
        )
        assertEquals(
            "Лаба • ауд. 515 • к. 12",
            SamgtuBuildings.formatLocation(lesson, compact = true, includeAddress = false),
        )
    }
}
