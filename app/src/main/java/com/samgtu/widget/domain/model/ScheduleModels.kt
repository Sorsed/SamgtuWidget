package com.samgtu.widget.domain.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Immutable
@Serializable
data class Faculty(
    val id: Int,
    val name: String,
)

@Immutable
@Serializable
data class StudentGroup(
    val id: Int,
    val name: String,
    val facultyId: Int,
    val course: Int,
)

@Immutable
@Serializable
enum class LessonType(val shortLabel: String) {
    LECTURE("Лекция"),
    PRACTICE("Практика"),
    LAB("Лаба"),
    EXAM("Экзамен"),
    OTHER("Занятие"),
}

@Immutable
@Serializable
data class Lesson(
    val slotNumber: Int,
    val startTime: String,
    val endTime: String,
    val discipline: String,
    val lessonType: LessonType,
    val auditorium: String,
    val building: String,
    val rawText: String,
)

@Immutable
@Serializable
data class DaySchedule(
    val dayNumber: Int,
    val dayName: String,
    val dateIso: String,
    val lessons: List<Lesson>,
)

@Immutable
@Serializable
data class WeekSchedule(
    val groupId: Int,
    val groupName: String,
    val weekNumber: Int,
    val weekTypeName: String,
    val updatedAtEpochMillis: Long,
    val days: List<DaySchedule>,
)
