package com.burnout.app.ui.workout

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import kotlinx.coroutines.launch
import com.burnout.app.R
import com.burnout.app.data.local.entity.Exercise
import com.burnout.app.data.local.entity.ProgressionProfile
import com.burnout.app.domain.model.ExerciseResult
import com.burnout.app.domain.model.WeightMode
import com.burnout.app.ui.viewmodel.ActiveWorkoutViewModel
import com.burnout.app.ui.viewmodel.WorkoutViewModel
import com.burnout.app.util.UnitSystem
import com.burnout.app.util.WeightConverter

@Composable
fun BattleReportScreen(
    onSaveComplete: () -> Unit,
    activeWorkoutViewModel: ActiveWorkoutViewModel = hiltViewModel(),
    workoutViewModel: WorkoutViewModel = hiltViewModel()
) {
    val activeState by activeWorkoutViewModel.uiState.collectAsState()
    val workoutState by workoutViewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()

    val results = activeState.battleResults
    val routineId = activeState.routine?.id
    val durationMinutes = activeState.battleDurationMinutes

    val unitSystem = if (workoutState.unitSystem.equals("imperial", ignoreCase = true)) {
        UnitSystem.IMPERIAL
    } else {
        UnitSystem.METRIC
    }

    val profile = ProgressionProfile.STANDARD

    var resultsVersion by remember { mutableIntStateOf(0) }
    val prCount = results.count { it.isPr }

    Scaffold(
        containerColor = Color.Black,
        bottomBar = {
            Surface(color = Color.Black, tonalElevation = 8.dp) {
                Button(
                    onClick = {
                        scope.launch {
                            results.forEach { result ->
                                val ratingEnum = when (result.difficultyRating) {
                                    1 -> com.burnout.app.domain.service.DifficultyRating.EASY
                                    3 -> com.burnout.app.domain.service.DifficultyRating.GOOD
                                    5 -> com.burnout.app.domain.service.DifficultyRating.FAIL
                                    else -> com.burnout.app.domain.service.DifficultyRating.HARD
                                }
                                val currentProgression = workoutViewModel.getExerciseProgression(result.exerciseId)
                                val newStallCount = if (ratingEnum == com.burnout.app.domain.service.DifficultyRating.HARD || ratingEnum == com.burnout.app.domain.service.DifficultyRating.FAIL) {
                                    (currentProgression?.consecutiveHardOrFailCount ?: 0) + 1
                                } else {
                                    0
                                }
                                workoutViewModel.saveExerciseProgression(
                                    com.burnout.app.data.local.entity.UserExerciseProgression(
                                        exerciseId = result.exerciseId,
                                        workingWeightKg = result.nextWeight,
                                        targetReps = result.nextTargetReps ?: result.repsAchieved.takeIf { it > 0 } ?: currentProgression?.targetReps,
                                        stepOverrideKg = currentProgression?.stepOverrideKg,
                                        lastRating = ratingEnum.name,
                                        consecutiveHardOrFailCount = newStallCount,
                                        lastUpdatedEpochMillis = System.currentTimeMillis()
                                    )
                                )
                            }
                            if (routineId != null) {
                                workoutViewModel.updateRoutineWeights(routineId, results)
                            }
                            onSaveComplete()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                        .height(64.dp),
                    shape = RoundedCornerShape(AppRadius.L),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text(stringResource(R.string.etch_in_stone).uppercase(), fontWeight = FontWeight.Black, fontSize = 16.sp, letterSpacing = 2.sp)
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp)
        ) {
            item {
                VictoryHeader(durationMinutes = durationMinutes, prCount = prCount)
                Spacer(Modifier.height(16.dp))
            }
            items(results, key = { it.exerciseId }) { result ->
                key(resultsVersion) {
                    val exercise = workoutState.exercises.find { it.id == result.exerciseId }

                    if (exercise == null) {
                        MissingExerciseCard(result)
                    } else if (!exercise.hasWeightProgression) {
                        CardioSummaryCard(result)
                    } else {
                        AdjustmentCard(
                            result = result,
                            exercise = exercise,
                            unitSystem = unitSystem,
                            profile = profile,
                            onRate = { rating ->
                                scope.launch {
                                    val minStepKg = workoutViewModel.resolveMinStepKg(exercise)
                                    val currentProgression = workoutViewModel.getExerciseProgression(exercise.id)
                                    adjustWeight(result, rating, exercise, workoutViewModel, minStepKg, currentProgression)
                                    resultsVersion++
                                }
                            }
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}

object AppRadius {
    val L = 28.dp
}

@Composable
private fun VictoryHeader(durationMinutes: Int, prCount: Int) {
    val theme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp, bottom = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(100.dp)
                .background(Color(0xFFFFC107).copy(alpha = 0.1f), CircleShape)
                .border(2.dp, Color(0xFFFFC107).copy(alpha = 0.2f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.EmojiEvents,
                contentDescription = null,
                tint = Color(0xFFFFC107),
                modifier = Modifier.size(56.dp)
            )
        }
        Spacer(Modifier.height(24.dp))
        Text(
            stringResource(R.string.victory).uppercase(),
            style = MaterialTheme.typography.displaySmall.copy(
                fontWeight = FontWeight.Black,
                letterSpacing = 12.sp,
                color = Color.White
            )
        )
        Spacer(Modifier.height(12.dp))
        Surface(
            color = theme.primary.copy(alpha = 0.1f),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(
                "$durationMinutes MIN · $prCount PR${if (prCount == 1) "" else "S"}",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                color = theme.primary,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            )
        }
    }
}

@Composable
private fun AdjustmentCard(
    result: ExerciseResult,
    exercise: Exercise,
    unitSystem: UnitSystem,
    profile: ProgressionProfile,
    onRate: (Int) -> Unit
) {
    val theme = MaterialTheme.colorScheme
    val unitString = if (unitSystem == UnitSystem.METRIC) "kg" else "lbs"
    val isPr = result.isPr
    val borderColor = if (isPr) Color(0xFFFFC107).copy(alpha = 0.4f) else theme.outlineVariant.copy(alpha = 0.2f)
    
    val displayWeightUsed = WeightConverter.displayWeight(result.weightUsed, unitSystem)
    val displayNextWeight = WeightConverter.displayWeight(result.nextWeight, unitSystem)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(if (isPr) 2.dp else 1.dp, borderColor, RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1C222B))
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isPr) {
                    Icon(Icons.Rounded.Star, contentDescription = stringResource(R.string.personal_record), tint = Color(0xFFFFC107), modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    result.exerciseName.uppercase(),
                    modifier = Modifier.weight(1f),
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.5.sp
                    )
                )
                Text(
                    "${"%.1f".format(displayWeightUsed).trimEnd('0').trimEnd('.')} $unitString",
                    color = Color.Gray,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }

            Spacer(Modifier.height(24.dp))
            Text(
                stringResource(R.string.battle_rating).uppercase(),
                color = Color.Gray,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )
            )
            Spacer(Modifier.height(16.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val canOfferEasyAndGood = result.canOfferEasyAndGood

                RatingButton(
                    modifier = Modifier.weight(1f),
                    isSelected = result.difficultyRating == 1,
                    enabled = canOfferEasyAndGood,
                    label = stringResource(R.string.easy).uppercase(),
                    color = Color(0xFF4CAF50),
                    onRate = { onRate(1) }
                )
                RatingButton(
                    modifier = Modifier.weight(1f),
                    isSelected = result.difficultyRating == 3,
                    enabled = canOfferEasyAndGood,
                    label = stringResource(R.string.good).uppercase(),
                    color = theme.primary,
                    onRate = { onRate(3) }
                )
                RatingButton(
                    modifier = Modifier.weight(1f),
                    isSelected = result.difficultyRating == 4,
                    enabled = true,
                    label = stringResource(R.string.hard).uppercase(),
                    color = Color(0xFFFF9800),
                    onRate = { onRate(4) }
                )
                RatingButton(
                    modifier = Modifier.weight(1f),
                    isSelected = result.difficultyRating == 5,
                    enabled = true,
                    label = stringResource(R.string.fail).uppercase(),
                    color = Color(0xFFF44336),
                    onRate = { onRate(5) }
                )
            }

            Spacer(Modifier.height(24.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
            Spacer(Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (result.nextTargetReps != null) stringResource(R.string.next_target_reps).uppercase() else stringResource(R.string.next_target_weight).uppercase(),
                    color = Color.Gray,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                )
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (result.nextTargetReps != null) {
                        val diff = result.nextTargetReps!! - result.repsAchieved
                        DirectionIndicator(diff.toDouble())
                        Spacer(Modifier.width(6.dp))
                        Text(
                            stringResource(R.string.next_target_reps_label, result.nextTargetReps.toString()).uppercase(),
                            color = if (diff > 0) Color(0xFF4CAF50) else if (diff < 0) Color(0xFFF44336) else Color.White,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black)
                        )
                    } else {
                        val diff = result.nextWeight - result.weightUsed
                        DirectionIndicator(diff)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "${"%.1f".format(displayNextWeight).trimEnd('0').trimEnd('.')} $unitString",
                            color = if (diff > 0) Color(0xFF4CAF50) else if (diff < 0) Color(0xFFF44336) else Color.White,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DirectionIndicator(diff: Double) {
    val icon = when {
        diff > 0 -> Icons.Rounded.ArrowUpward
        diff < 0 -> Icons.Rounded.ArrowDownward
        else -> Icons.Rounded.HorizontalRule
    }
    val color = when {
        diff > 0 -> Color(0xFF4CAF50)
        diff < 0 -> Color(0xFFF44336)
        else -> Color.Gray
    }
    Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
}

@Composable
private fun RatingButton(
    modifier: Modifier = Modifier,
    isSelected: Boolean,
    enabled: Boolean = true,
    label: String,
    color: Color,
    onRate: () -> Unit
) {
    Box(
        modifier = modifier
            .padding(horizontal = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) color.copy(alpha = 0.15f) else Color(0xFF2C343E))
            .border(2.dp, if (isSelected) color else Color.Transparent, RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onRate)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (!enabled) Color.Gray.copy(alpha = 0.3f) else if (isSelected) color else Color.Gray,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.sp
        )
    }
}

@Composable
private fun CardioSummaryCard(result: ExerciseResult) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1C222B))
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Text(result.exerciseName.uppercase(), color = Color.White, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black, letterSpacing = 1.5.sp))
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.cardio_logged_message), color = Color.Gray, fontSize = 13.sp)
        }
    }
}

@Composable
private fun MissingExerciseCard(result: ExerciseResult) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1C222B))
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Text(result.exerciseName.uppercase(), color = Color.White, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black, letterSpacing = 1.5.sp))
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.exercise_removed_from_library), color = Color.Gray, fontSize = 13.sp)
        }
    }
}

private fun adjustWeight(
    result: ExerciseResult,
    ratingInt: Int,
    exercise: Exercise,
    workoutViewModel: WorkoutViewModel,
    minStepKg: Double,
    currentProgression: com.burnout.app.data.local.entity.UserExerciseProgression?
) {
    result.difficultyRating = ratingInt

    if (!exercise.hasWeightProgression) return

    val ratingEnum = when (ratingInt) {
        1 -> com.burnout.app.domain.service.DifficultyRating.EASY
        3 -> com.burnout.app.domain.service.DifficultyRating.GOOD
        5 -> com.burnout.app.domain.service.DifficultyRating.FAIL
        else -> com.burnout.app.domain.service.DifficultyRating.HARD
    }

    val isSignedOrAssisted = exercise.supportsAssistance || (exercise.supportsBodyweight && result.weightMode == WeightMode.BODYWEIGHT)
    val input = com.burnout.app.domain.service.ProgressionInput(
        currentWorkingWeightKg = result.weightUsed,
        targetReps = result.repsAchieved.coerceAtLeast(1),
        performedSets = emptyList(),
        minStepKg = minStepKg,
        isSignedOrAssisted = isSignedOrAssisted,
        consecutiveHardOrFailCount = currentProgression?.consecutiveHardOrFailCount ?: 0
    )

    val progressionResult = workoutViewModel.progressionService.calculateNextProgression(input, ratingEnum)
    result.nextWeight = progressionResult.nextWorkingWeightKg
}
