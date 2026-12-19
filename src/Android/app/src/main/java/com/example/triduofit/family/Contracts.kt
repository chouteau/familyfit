package com.example.triduofit.family

import com.example.triduofit.model.*
import kotlinx.serialization.Serializable

@Serializable data class ServerExercise(val id: String, val name: String, val equipmentId: String = "BODYWEIGHT", val muscle: String = "", val targetType: String = "time", val instructions: String = "", val postureTip: String = "", val imageUrl: String? = null, val videoUrl: String? = null, val sets: Int = 3, val target: Int = 40, val restSeconds: Int = 20)
@Serializable data class FamilyDay(val id: String, val programId: String, val date: String, val title: String, val locationId: String? = null, val locationName: String = "", val durationMinutes: Int = 30, val isRest: Boolean = false, val exercises: List<ServerExercise> = emptyList()) {
    fun nativeSession() = WorkoutSession(
        id = id, dayOfWeek = java.time.LocalDate.parse(date).dayOfWeek.value,
        dayName = java.time.LocalDate.parse(date).dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.FRENCH),
        splitType = SplitType.SPLIT_BODYWEIGHT, isRestDay = isRest, estimatedDurationMinutes = durationMinutes,
        title = title, subtitle = locationName, programDayId = id,
        exercises = exercises.flatMap { e -> (1..e.sets).map { set -> Exercise(
            id = e.id, name = "${e.name} — série $set/${e.sets}", equipment = runCatching { EquipmentType.valueOf(e.equipmentId) }.getOrDefault(EquipmentType.BODYWEIGHT),
            targetMuscle = e.muscle, targetType = if (e.targetType == "repetitions") TargetType.REPETITIONS else TargetType.TIME_SECONDS,
            targetCount = e.target, repUnitLabel = if (e.targetType == "repetitions") "RÉPÉTITIONS" else "SECONDES", restSeconds = e.restSeconds,
            voiceCue = e.instructions, postureTip = e.postureTip, animationType = AnimationType.GENERAL_FITNESS,
            drawableResName = e.imageUrl?.substringAfterLast('/')?.substringBeforeLast('.'), videoResName = e.videoUrl?.substringAfterLast('/')?.substringBeforeLast('.'),
            cachedImageUrl = e.imageUrl, cachedVideoUrl = e.videoUrl
        ) } }
    )
}
@Serializable data class WorkoutCheckpoint(val currentExerciseIndex: Int = 0, val secondsRemaining: Int = 0, val stepState: String = "WAITING_FOR_GO", val completedIndices: List<Int> = emptyList(), val skippedIndices: List<Int> = emptyList())
