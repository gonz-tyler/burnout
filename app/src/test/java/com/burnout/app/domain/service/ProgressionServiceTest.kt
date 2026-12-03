package com.burnout.app.domain.service

import com.burnout.app.data.local.entity.SetType
import com.burnout.app.domain.model.Equipment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressionServiceTest {

    private val service = ProgressionService()

    @Test
    fun testMinStepResolutionOrder() {
        // First match wins: Override > User Equipment > Default
        assertEquals(
            1.25,
            ProgressionService.resolveMinStepKg(
                exerciseOverrideStepKg = 1.25,
                userEquipmentStepKg = 5.0,
                equipment = Equipment.FREE_WEIGHTS
            ),
            0.001
        )

        assertEquals(
            5.0,
            ProgressionService.resolveMinStepKg(
                exerciseOverrideStepKg = null,
                userEquipmentStepKg = 5.0,
                equipment = Equipment.FREE_WEIGHTS
            ),
            0.001
        )

        assertEquals(
            2.0,
            ProgressionService.resolveMinStepKg(
                exerciseOverrideStepKg = null,
                userEquipmentStepKg = null,
                equipment = Equipment.FREE_WEIGHTS
            ),
            0.001
        )
    }

    @Test
    fun testStandardWeightedProgressionBumps() {
        // 100 kg working weight, minStep = 2.5 kg
        // EASY (+5% = 5 kg -> 105 kg)
        val easyInput = ProgressionInput(
            currentWorkingWeightKg = 100.0,
            targetReps = 8,
            performedSets = listOf(
                PerformedSetInfo(SetType.NORMAL, 8, 100.0),
                PerformedSetInfo(SetType.NORMAL, 8, 100.0)
            ),
            minStepKg = 2.5,
            isSignedOrAssisted = false
        )
        val easyRes = service.calculateNextProgression(easyInput, DifficultyRating.EASY)
        assertEquals(105.0, easyRes.nextWorkingWeightKg, 0.001)
        assertTrue(easyRes.canOfferEasyAndGood)
        assertEquals(0, easyRes.nextConsecutiveHardOrFailCount)

        // GOOD (+2.5% = 2.5 kg -> 102.5 kg)
        val goodRes = service.calculateNextProgression(easyInput, DifficultyRating.GOOD)
        assertEquals(102.5, goodRes.nextWorkingWeightKg, 0.001)

        // HARD (0% -> 100 kg)
        val hardRes = service.calculateNextProgression(easyInput, DifficultyRating.HARD)
        assertEquals(100.0, hardRes.nextWorkingWeightKg, 0.001)
        assertEquals(1, hardRes.nextConsecutiveHardOrFailCount)

        // FAIL (-5% = -5 kg -> 95 kg)
        val failRes = service.calculateNextProgression(easyInput, DifficultyRating.FAIL)
        assertEquals(95.0, failRes.nextWorkingWeightKg, 0.001)
        assertEquals(1, failRes.nextConsecutiveHardOrFailCount)
    }

    @Test
    fun testMinimumStepFloorForBumps() {
        // Small working weight: 10 kg, minStep = 2.5 kg
        // 5% of 10 is 0.5 kg, which is less than minStep 2.5 kg -> Floor rule forces bump to 1 step (2.5 kg) -> 12.5 kg
        val input = ProgressionInput(
            currentWorkingWeightKg = 10.0,
            targetReps = 8,
            performedSets = listOf(PerformedSetInfo(SetType.NORMAL, 8, 10.0)),
            minStepKg = 2.5,
            isSignedOrAssisted = false
        )
        val res = service.calculateNextProgression(input, DifficultyRating.GOOD)
        assertEquals(12.5, res.nextWorkingWeightKg, 0.001)
    }

    @Test
    fun testMissedRepsBlocksEasyAndGood() {
        // Target = 8, but performed = 7 reps
        val input = ProgressionInput(
            currentWorkingWeightKg = 80.0,
            targetReps = 8,
            performedSets = listOf(
                PerformedSetInfo(SetType.NORMAL, 8, 80.0),
                PerformedSetInfo(SetType.NORMAL, 7, 80.0) // missed rep
            ),
            minStepKg = 2.5,
            isSignedOrAssisted = false
        )

        val res = service.calculateNextProgression(input, DifficultyRating.EASY)
        assertFalse(res.canOfferEasyAndGood)
        assertEquals(DifficultyRating.HARD, res.ratingApplied) // Downgraded to HARD
        assertEquals(80.0, res.nextWorkingWeightKg, 0.001)
    }

    @Test
    fun testSignedOrAssistedLoads() {
        // Assisted pull-up: -20 kg (20 kg assistance), minStep = 2.5 kg
        // EASY (+2 steps = +5 kg -> -15 kg assistance)
        val input = ProgressionInput(
            currentWorkingWeightKg = -20.0,
            targetReps = 5,
            performedSets = listOf(PerformedSetInfo(SetType.NORMAL, 5, -20.0)),
            minStepKg = 2.5,
            isSignedOrAssisted = true
        )

        val easyRes = service.calculateNextProgression(input, DifficultyRating.EASY)
        assertEquals(-15.0, easyRes.nextWorkingWeightKg, 0.001)

        // GOOD (+1 step = +2.5 kg -> -17.5 kg assistance)
        val goodRes = service.calculateNextProgression(input, DifficultyRating.GOOD)
        assertEquals(-17.5, goodRes.nextWorkingWeightKg, 0.001)

        // FAIL (-1 step = -2.5 kg -> -22.5 kg assistance)
        val failRes = service.calculateNextProgression(input, DifficultyRating.FAIL)
        assertEquals(-22.5, failRes.nextWorkingWeightKg, 0.001)
    }

    @Test
    fun testStallRule() {
        // 2 consecutive HARD or FAIL ratings -> future EASY/GOOD bump is capped at 1 step (2.5 kg)
        val stalledInput = ProgressionInput(
            currentWorkingWeightKg = 100.0,
            targetReps = 5,
            performedSets = listOf(PerformedSetInfo(SetType.NORMAL, 5, 100.0)),
            minStepKg = 2.5,
            isSignedOrAssisted = false,
            consecutiveHardOrFailCount = 2
        )

        val easyRes = service.calculateNextProgression(stalledInput, DifficultyRating.EASY)
        assertEquals(102.5, easyRes.nextWorkingWeightKg, 0.001) // 100 + 2.5 step instead of 105 (+5%)
        assertEquals(0, easyRes.nextConsecutiveHardOrFailCount) // Reset stall count on EASY/GOOD
    }

    @Test
    fun testWarmupPrefillCalculation() {
        // 100 kg working weight * 0.8 = 80 kg, minStep = 2.5 kg -> 80 kg
        assertEquals(80.0, ProgressionService.calculateWarmupWeight(100.0, 2.5), 0.001)

        // 77 kg working weight * 0.8 = 61.6 kg, rounded DOWN to 2.5 kg step -> 60.0 kg
        assertEquals(60.0, ProgressionService.calculateWarmupWeight(77.0, 2.5), 0.001)

        // Bound by minWeight (e.g. empty bar 20 kg)
        assertEquals(20.0, ProgressionService.calculateWarmupWeight(20.0, 2.5, minWeightKg = 20.0), 0.001)
    }
}
