package com.samgtu.widget.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class BuildingInfo(
    val number: String,
    val name: String,
    val address: String,
    val lat: Double,
    val lon: Double,
)

object SamgtuBuildings {

    private val buildings = mapOf(
        "1" to BuildingInfo("1", "Корпус № 1", "ул. Первомайская, 18", 53.2087, 50.1257),
        "2" to BuildingInfo("2", "Корпус № 2", "ул. Куйбышева, 153", 53.1959, 50.1046),
        "3" to BuildingInfo("3", "Корпус № 3", "ул. Молодогвардейская, 196", 53.2022, 50.1188),
        "6" to BuildingInfo("6", "Корпус № 6", "ул. Галактионовская, 141", 53.2023, 50.1205),
        "7" to BuildingInfo("7", "Корпус № 7", "ул. Первомайская, 1", 53.2066, 50.1232),
        "8" to BuildingInfo("8", "Корпус № 8", "ул. Молодогвардейская, 133", 53.2010, 50.1280),
        "9" to BuildingInfo("9", "Корпус № 9", "ул. Первомайская, 21", 53.2093, 50.1264),
        "10" to BuildingInfo("10", "Корпус № 10", "ул. Молодогвардейская, 244", 53.2045, 50.1219),
        "12" to BuildingInfo("12", "Корпус № 12", "ул. Циолковского, 1", 53.2078, 50.1340),
    )

    fun find(buildingNumber: String): BuildingInfo? =
        buildings[buildingNumber.trim()]

    fun formatLocation(
        lesson: Lesson,
        compact: Boolean = false,
        includeAddress: Boolean = true,
    ): String = buildString {
        append(lesson.lessonType.shortLabel)
        if (lesson.auditorium.isNotBlank()) {
            append(" • ауд. ${lesson.auditorium}")
        }
        if (lesson.building.isNotBlank()) {
            append(" • к. ${lesson.building}")
            if (includeAddress) {
                val info = find(lesson.building)
                if (info != null) {
                    if (compact) {
                        append(" (${info.address})")
                    } else {
                        append(" — ${info.address}")
                    }
                }
            }
        }
    }

    fun geoUri(buildingNumber: String): String? {
        val info = find(buildingNumber) ?: return null
        return "geo:${info.lat},${info.lon}?q=${info.lat},${info.lon}(СамГТУ ${info.name}, ${info.address})"
    }
}
