package com.burnout.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.burnout.app.data.local.entity.UserExerciseProgression
import kotlinx.coroutines.flow.Flow

@Dao
interface UserExerciseProgressionDao {

    @Query("SELECT * FROM user_exercise_progressions WHERE exerciseId = :exerciseId")
    suspend fun getByExerciseId(exerciseId: String): UserExerciseProgression?

    @Query("SELECT * FROM user_exercise_progressions WHERE exerciseId = :exerciseId")
    fun observeByExerciseId(exerciseId: String): Flow<UserExerciseProgression?>

    @Query("SELECT * FROM user_exercise_progressions")
    suspend fun getAll(): List<UserExerciseProgression>

    @Query("SELECT * FROM user_exercise_progressions")
    fun observeAll(): Flow<List<UserExerciseProgression>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(progression: UserExerciseProgression)
}
