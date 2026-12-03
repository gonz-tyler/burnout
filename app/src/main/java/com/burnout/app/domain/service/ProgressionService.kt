package com.burnout.app.domain.service

import com.burnout.app.data.local.entity.SetType
import com.burnout.app.domain.model.Equipment
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

enum class DifficultyRating {
    EASY,
    GOOD,
    HARD,
    FAIL
}

data class PerformedSetInfo(
    val setType: SetType,
    val repsAchieved: Int?,
    val weightKg: Double?
)

data class ProgressionInput(
    val currentWorkingWeightKg: Double?,
    val targetReps: Int,
    val performedSets: List<PerformedSetInfo>,
    val minStepKg: Double,
    val isSignedOrAssisted: Boolean,
    val consecutiveHardOrFailCount: Int = 0
)

data class ProgressionResult(
    val nextWorkingWeightKg: Double,
    val canOfferEasyAndGood: Boolean,
    val nextConsecutiveHardOrFailCount: Int,
    val ratingApplied: DifficultyRating
)

@Singleton
class ProgressionService @Inject constructor() {

    companion object {
        const val WARMUP_FRACTION = 0.8
        const val EASY_BUMP_PERCENT = 0.05
        const val GOOD_BUMP_PERCENT = 0.025
        const val FAIL_DECREASE_PERCENT = 0.05

        fun defaultMinStepKg(equipment: Equipment): Double = when (equipment) {
            Equipment.FREE_WEIGHTS -> 2.0
            Equipment.CABLE_MACHINE -> 2.5
            Equipment.PLATE_LOADED_MACHINE, Equipment.SMITH_MACHINE -> 5.0
            Equipment.BODYWEIGHT, Equipment.BAND -> 2.5
        }

        fun resolveMinStepKg(
            exerciseOverrideStepKg: Double?,
            userEquipmentStepKg: Double?,
            equipment: Equipment
        ): Double {
            if (exerciseOverrideStepKg != null && exerciseOverrideStepKg > 0.0) {
                return exerciseOverrideStepKg
            }
            if (userEquipmentStepKg != null && userEquipmentStepKg > 0.0) {
                return userEquipmentStepKg
            }
            return defaultMinStepKg(equipment)
        }

        fun roundToStep(value: Double, step: Double): Double {
            if (step <= 0.0) return value
            return (value / step).roundToInt() * step
        }

        fun roundDownToStep(value: Double, step: Double): Double {
            if (step <= 0.0) return value
            return (value / step).toInt() * step
        }

        fun calculateWarmupWeight(
            workingWeightKg: Double,
            minStepKg: Double,
            minWeightKg: Double = 0.0
        ): Double {
            val raw = workingWeightKg * WARMUP_FRACTION
            val rounded = roundDownToStep(raw, minStepKg)
            return maxOf(minWeightKg, rounded)
        }

        fun checkCanOfferEasyAndGood(
            targetReps: Int,
            performedSets: List<PerformedSetInfo>
        ): Boolean {
            val workingSets = performedSets.filter {
                it.setType == SetType.NORMAL || it.setType == SetType.DROPSET || it.setType == SetType.FAILURE
            }
            if (workingSets.isEmpty()) return true
            return workingSets.all { (it.repsAchieved ?: 0) >= targetReps }
        }
    }

    fun calculateNextProgression(
        input: ProgressionInput,
        chosenRating: DifficultyRating
    ): ProgressionResult {
        val currentWeight = input.currentWorkingWeightKg ?: 0.0
        val canOfferEasyAndGood = checkCanOfferEasyAndGood(input.targetReps, input.performedSets)

        val effectiveRating = if (!canOfferEasyAndGood && (chosenRating == DifficultyRating.EASY || chosenRating == DifficultyRating.GOOD)) {
            DifficultyRating.HARD
        } else {
            chosenRating
        }

        val isStalled = input.consecutiveHardOrFailCount >= 2
        val step = maxOf(0.1, input.minStepKg)

        val nextWeight = if (input.isSignedOrAssisted) {
            val stepChange = when (effectiveRating) {
                DifficultyRating.EASY -> if (isStalled) 1 else 2
                DifficultyRating.GOOD -> 1
                DifficultyRating.HARD -> 0
                DifficultyRating.FAIL -> -1
            }
            roundToStep(currentWeight + stepChange * step, step)
        } else {
            when (effectiveRating) {
                DifficultyRating.EASY -> {
                    val bump = if (isStalled) step else maxOf(currentWeight * EASY_BUMP_PERCENT, step)
                    roundToStep(currentWeight + bump, step)
                }
                DifficultyRating.GOOD -> {
                    val bump = if (isStalled) step else maxOf(currentWeight * GOOD_BUMP_PERCENT, step)
                    roundToStep(currentWeight + bump, step)
                }
                DifficultyRating.HARD -> {
                    roundToStep(currentWeight, step)
                }
                DifficultyRating.FAIL -> {
                    val decrease = maxOf(currentWeight * FAIL_DECREASE_PERCENT, step)
                    roundToStep((currentWeight - decrease).coerceAtLeast(0.0), step)
                }
            }
        }

        val nextConsecutiveCount = if (effectiveRating == DifficultyRating.HARD || effectiveRating == DifficultyRating.FAIL) {
            input.consecutiveHardOrFailCount + 1
        } else {
            0
        }

        return ProgressionResult(
            nextWorkingWeightKg = nextWeight,
            canOfferEasyAndGood = canOfferEasyAndGood,
            nextConsecutiveHardOrFailCount = nextConsecutiveCount,
            ratingApplied = effectiveRating
        )
    }
}
