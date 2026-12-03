package com.burnout.app.ui.workout

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.burnout.app.data.local.entity.Exercise
import com.burnout.app.data.local.entity.RoutineExercise
import com.burnout.app.ui.routine.components.RoutineExerciseCard
import com.burnout.app.ui.viewmodel.ActiveWorkoutViewModel
import com.burnout.app.ui.viewmodel.RestTimerViewModel
import com.burnout.app.ui.viewmodel.WorkoutViewModel
import kotlinx.coroutines.launch

@Composable
fun ExerciseCard(
    modifier: Modifier = Modifier,
    routineExercise: RoutineExercise,
    exerciseDetails: Exercise,
    exerciseIndex: Int,
    isMetric: Boolean,
    activeViewModel: ActiveWorkoutViewModel,
    workoutViewModel: WorkoutViewModel,
    restTimerViewModel: RestTimerViewModel,
    setCompletionStatus: Map<String, Boolean>,
    onShowTypePicker: (Int) -> Unit,
    onReorder: () -> Unit,
) {
    var minStepKg by remember { mutableDoubleStateOf(2.5) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(routineExercise.exerciseId) {
        minStepKg = workoutViewModel.resolveMinStepKg(exerciseDetails)
    }

    RoutineExerciseCard(
        modifier = modifier,
        exercise = routineExercise,
        exerciseDetails = exerciseDetails,
        unitSystem = if (isMetric) "metric" else "imperial",
        showPrev = true,
        onUpdateExercise = { updated ->
            activeViewModel.updateLiveExercise(exerciseIndex, updated)
        },
        onDeleteExercise = {
            activeViewModel.deleteExercise(exerciseIndex)
        },
        onAddSet = {
            activeViewModel.addSet(exerciseIndex)
        },
        onUpdateSet = { setIndex, updatedSet ->
            activeViewModel.updateSetData(exerciseIndex, setIndex, updatedSet)
        },
        onDeleteSet = { setIndex ->
            activeViewModel.removeSet(exerciseIndex, setIndex)
        },
        onShowTypePicker = onShowTypePicker,
        setCompletionStatus = setCompletionStatus,
        onToggleCompletion = { setIndex ->
            val wasAlreadyCompleted = activeViewModel.isSetCompleted(exerciseIndex, setIndex)
            activeViewModel.toggleSetCompletion(exerciseIndex, setIndex)
            if (!wasAlreadyCompleted) {
                restTimerViewModel.start(routineExercise.restTimeInSeconds)
            }
        },
        getPreviousSet = { setIndex ->
            workoutViewModel.getPreviousSet(routineExercise.exerciseId, setIndex)
        },
        onReorder = onReorder,
        minStepKg = minStepKg,
        onUpdateStepOverride = { newStep ->
            minStepKg = newStep
            scope.launch {
                val current = workoutViewModel.getExerciseProgression(exerciseDetails.id)
                workoutViewModel.saveExerciseProgression(
                    com.burnout.app.data.local.entity.UserExerciseProgression(
                        exerciseId = exerciseDetails.id,
                        workingWeightKg = current?.workingWeightKg,
                        targetReps = current?.targetReps,
                        stepOverrideKg = newStep,
                        lastRating = current?.lastRating,
                        consecutiveHardOrFailCount = current?.consecutiveHardOrFailCount ?: 0
                    )
                )
            }
        }
    )
}
