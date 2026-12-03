package com.burnout.app.domain.model

import com.burnout.app.data.local.entity.Exercise
import kotlinx.serialization.json.Json
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ExerciseValidationTest {

    @Test
    fun validateStandardizedExercisesJson() {
        val jsonFile = File("src/main/assets/data/standardized_exercises.json")
        assertTrue("standardized_exercises.json asset file must exist", jsonFile.exists())

        val jsonString = jsonFile.readText()
        val json = Json { ignoreUnknownKeys = true }

        val exercises = json.decodeFromString<List<Exercise>>(jsonString)
        assertFalse("Exercises list should not be empty", exercises.isEmpty())

        val uniqueIds = mutableSetOf<String>()

        for (exercise in exercises) {
            assertTrue("Duplicate exercise ID found: ${exercise.id}", uniqueIds.add(exercise.id))
            assertNotNull("Equipment enum should be parsed for exercise ${exercise.id}", exercise.equipment)
            assertFalse("Targeted muscles should not be empty for exercise ${exercise.id}", exercise.targetedMuscles.isEmpty())

            for ((muscle, percentage) in exercise.targetedMuscles) {
                assertNotNull("Muscle enum should be valid for exercise ${exercise.id}", muscle)
                assertTrue("Percentage should be positive for exercise ${exercise.id}", percentage > 0.0)
            }
        }
    }
}
