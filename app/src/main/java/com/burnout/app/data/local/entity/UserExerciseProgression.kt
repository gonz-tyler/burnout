package com.burnout.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "user_exercise_progressions")
data class UserExerciseProgression(
    @PrimaryKey val exerciseId: String,
    val workingWeightKg: Double? = null,
    val targetReps: Int? = null,
    val stepOverrideKg: Double? = null,
    val lastRating: String? = null,
    val consecutiveHardOrFailCount: Int = 0,
    val lastUpdatedEpochMillis: Long = System.currentTimeMillis()
)
