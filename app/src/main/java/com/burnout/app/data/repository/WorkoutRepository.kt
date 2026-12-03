package com.burnout.app.data.repository

import com.burnout.app.data.local.dao.BodyMeasurementDao
import com.burnout.app.data.local.dao.ExerciseDao
import com.burnout.app.data.local.dao.RoutineDao
import com.burnout.app.data.local.dao.WorkoutPlanDao
import com.burnout.app.data.local.dao.WorkoutSessionDao
import com.burnout.app.data.local.dao.UserExerciseProgressionDao
import com.burnout.app.data.local.entity.BodyMeasurement
import com.burnout.app.data.local.entity.Exercise
import com.burnout.app.data.local.entity.Routine
import com.burnout.app.data.local.entity.UserExerciseProgression
import com.burnout.app.data.local.entity.WorkoutPlan
import com.burnout.app.data.local.entity.WorkoutSession
import kotlinx.coroutines.flow.Flow
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

// Full port of workout_repository.dart's public surface — one façade over
// all five DAOs, injected into ViewModels. No init()/open() step needed;
// Room's database instance is provided already-built by DatabaseModule.
@Singleton
class WorkoutRepository @Inject constructor(
    private val exerciseDao: ExerciseDao,
    private val bodyMeasurementDao: BodyMeasurementDao,
    private val routineDao: RoutineDao,
    private val workoutPlanDao: WorkoutPlanDao,
    private val workoutSessionDao: WorkoutSessionDao,
    private val userExerciseProgressionDao: UserExerciseProgressionDao
) {
    // --- EXERCISES ---
    fun observeExercises(): Flow<List<Exercise>> = exerciseDao.observeAll()

    suspend fun getExercises(): List<Exercise> = exerciseDao.getAll()

    suspend fun getExerciseById(id: String): Exercise? = exerciseDao.getById(id)

    suspend fun addExercises(exercises: List<Exercise>) = exerciseDao.insertAll(exercises)

    suspend fun exerciseCount(): Int = exerciseDao.count()

    // --- BODY MEASUREMENTS ---
    suspend fun getBodyMeasurements(): List<BodyMeasurement> =
        bodyMeasurementDao.getAll().sortedBy { it.date }

    suspend fun addMeasurement(measurement: BodyMeasurement) =
        bodyMeasurementDao.insert(measurement)

    suspend fun deleteMeasurement(id: String) = bodyMeasurementDao.deleteById(id)

    suspend fun syncHealthConnectMeasurements(healthConnectService: com.burnout.app.domain.service.HealthConnectService) {
        val hcMeasurements = healthConnectService.readMeasurements()
        if (hcMeasurements.isEmpty()) return

        val localMeasurements = bodyMeasurementDao.getAll()
        val zone = java.time.ZoneId.systemDefault()
        val localByDay = localMeasurements.associateBy {
            java.time.Instant.ofEpochMilli(it.date).atZone(zone).toLocalDate().toEpochDay()
        }

        for (hc in hcMeasurements) {
            val day = java.time.Instant.ofEpochMilli(hc.date).atZone(zone).toLocalDate().toEpochDay()
            val existing = localByDay[day]

            if (existing == null) {
                bodyMeasurementDao.insert(hc)
            } else if (existing.source == "HEALTH_CONNECT") {
                // Update existing Health Connect entry with latest synced data
                val updated = existing.copy(
                    weightKg = hc.weightKg ?: existing.weightKg,
                    bodyFatPercentage = hc.bodyFatPercentage ?: existing.bodyFatPercentage,
                    healthConnectId = hc.healthConnectId ?: existing.healthConnectId
                )
                bodyMeasurementDao.insert(updated)
            } else if (existing.source == "MANUAL") {
                // Keep manual entry, but enrich with Health Connect data if manual entry was missing weight/bodyfat
                var modified = false
                var weight = existing.weightKg
                var fat = existing.bodyFatPercentage

                if (weight == null && hc.weightKg != null) {
                    weight = hc.weightKg
                    modified = true
                }
                if (fat == null && hc.bodyFatPercentage != null) {
                    fat = hc.bodyFatPercentage
                    modified = true
                }

                if (modified) {
                    bodyMeasurementDao.insert(
                        existing.copy(
                            weightKg = weight,
                            bodyFatPercentage = fat,
                            healthConnectId = hc.healthConnectId ?: existing.healthConnectId
                        )
                    )
                }
            }
        }
    }

    // --- ROUTINES ---
    fun observeRoutines(): Flow<List<Routine>> = routineDao.observeAll()

    suspend fun getRoutines(): List<Routine> = routineDao.getAll()

    // addRoutine and updateRoutine both just upsert — Hive's box.put(id, ...)
    // did the same insert-or-overwrite job under both Dart method names.
    suspend fun addRoutine(routine: Routine) = routineDao.upsert(routine)

    suspend fun updateRoutine(routine: Routine) = routineDao.upsert(routine)

    suspend fun deleteRoutine(id: String) = routineDao.deleteById(id)

    suspend fun duplicateRoutine(id: String) {
        val original = routineDao.getById(id) ?: return
        val duplicated = original.copy(
            id = UUID.randomUUID().toString(),
            name = "${original.name} (Copy)",
            sortOrder = routineDao.count()
        )
        routineDao.upsert(duplicated)
    }

    // --- WORKOUT PLANS ---
    suspend fun getWorkoutPlans(): List<WorkoutPlan> = workoutPlanDao.getAll()

    suspend fun addWorkoutPlan(plan: WorkoutPlan) = workoutPlanDao.upsert(plan)

    suspend fun deleteWorkoutPlan(id: String) = workoutPlanDao.deleteById(id)

    // --- WORKOUT SESSIONS ---
    fun observeWorkoutSessions(): Flow<List<WorkoutSession>> =
        workoutSessionDao.observeAllSortedByDate()

    suspend fun getWorkoutSessions(): List<WorkoutSession> =
        workoutSessionDao.getAllSortedByDate()

    suspend fun addWorkoutSession(session: WorkoutSession) =
        workoutSessionDao.insert(session)

    // --- EXERCISE PROGRESSION ---
    suspend fun getExerciseProgression(exerciseId: String): UserExerciseProgression? =
        userExerciseProgressionDao.getByExerciseId(exerciseId)

    fun observeExerciseProgressions(): Flow<List<UserExerciseProgression>> =
        userExerciseProgressionDao.observeAll()

    suspend fun saveExerciseProgression(progression: UserExerciseProgression) =
        userExerciseProgressionDao.upsert(progression)
}
