package com.burnout.app.ui.routine.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.burnout.app.R
import com.burnout.app.data.local.entity.Exercise
import com.burnout.app.data.local.entity.PlannedSet
import com.burnout.app.data.local.entity.RoutineExercise
import com.burnout.app.data.local.entity.SetType
import com.burnout.app.data.local.entity.abbreviationRes
import com.burnout.app.util.UnitSystem
import com.burnout.app.util.WeightConverter
import kotlin.math.abs

enum class LocalWeightMode { WEIGHTED, BODYWEIGHT, ASSISTED }

@Composable
fun SetTypeSelectionContent(
    selectedType: SetType,
    onTypeSelected: (SetType) -> Unit,
    onDeleteSet: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 32.dp)
    ) {
        Text(
            text = stringResource(R.string.set_type),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            textAlign = TextAlign.Center,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp
        )
        TypeOptionItem(SetType.NORMAL, stringResource(R.string.set_type_normal), Color.Gray, selectedType == SetType.NORMAL, onTypeSelected)
        TypeOptionItem(SetType.WARMUP, stringResource(R.string.set_type_warmup), Color(0xFFFFA500), selectedType == SetType.WARMUP, onTypeSelected)
        TypeOptionItem(SetType.DROPSET, stringResource(R.string.set_type_dropset), Color(0xFFA020F0), selectedType == SetType.DROPSET, onTypeSelected)
        TypeOptionItem(SetType.FAILURE, stringResource(R.string.set_type_failure), Color.Red, selectedType == SetType.FAILURE, onTypeSelected)

        if (onDeleteSet != null) {
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            ListItem(
                modifier = Modifier.clickable { onDeleteSet() },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                headlineContent = {
                    Text(
                        stringResource(R.string.delete_set),
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                },
                leadingContent = {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            )
        }
    }
}

@Composable
private fun TypeOptionItem(
    type: SetType,
    label: String,
    color: Color,
    isSelected: Boolean,
    onTypeSelected: (SetType) -> Unit
) {
    ListItem(
        modifier = Modifier.clickable { onTypeSelected(type) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        headlineContent = { Text(label, color = MaterialTheme.colorScheme.onSurface) },
        leadingContent = {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .background(if (type == SetType.NORMAL) MaterialTheme.colorScheme.onSurfaceVariant else color, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(stringResource(type.abbreviationRes), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        },
        trailingContent = {
            if (isSelected) {
                Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF0091FF))
            }
        }
    )
}

@Composable
fun RoutineExerciseCard(
    exercise: RoutineExercise,
    exerciseDetails: Exercise?,
    unitSystem: String,
    showPrev: Boolean,
    onUpdateExercise: (RoutineExercise) -> Unit,
    onDeleteExercise: () -> Unit,
    onAddSet: () -> Unit,
    onUpdateSet: (Int, PlannedSet) -> Unit,
    onDeleteSet: (Int) -> Unit,
    onShowTypePicker: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onReorder: (() -> Unit)? = null,
    setCompletionStatus: Map<String, Boolean>? = null,
    onToggleCompletion: ((Int) -> Unit)? = null,
    getPreviousSet: ((Int) -> com.burnout.app.data.local.entity.PerformedSet?)? = null,
    minStepKg: Double = 2.5,
    onUpdateStepOverride: ((Double) -> Unit)? = null
) {
    var showStepDialog by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = exercise.exerciseName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.clickable(enabled = onUpdateStepOverride != null) {
                        showStepDialog = true
                    }
                ) {
                    Text(
                        text = "Step: ${minStepKg.toString().removeSuffix(".0")}kg",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${stringResource(R.string.rest_label)}: ${stringResource(R.string.rest_value, exercise.restTimeInSeconds)}",
                    color = MaterialTheme.colorScheme.secondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { /* Rest picker? */ }
                )
                Spacer(Modifier.width(4.dp))

                var menuExpanded by remember { mutableStateOf(false) }
                Box {
                    IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(32.dp)) {
                        Icon(
                            Icons.Default.MoreVert,
                            contentDescription = stringResource(R.string.exercise_options),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        if (onReorder != null) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.menu_reorder_exercises)) },
                                leadingIcon = { Icon(Icons.Default.SwapVert, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onReorder()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = {
                                Text(
                                    stringResource(R.string.menu_remove_exercise),
                                    color = MaterialTheme.colorScheme.error
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDeleteExercise()
                            }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 16.dp),
            color = MaterialTheme.colorScheme.outlineVariant
        )
        Spacer(Modifier.height(12.dp))

        // Weight Mode Detection
        val firstSet = exercise.plannedSets.firstOrNull()
        val weightValue = firstSet?.targetWeight ?: 0.0

        var activeMode by remember(exercise.exerciseId) {
            mutableStateOf(
                when {
                    weightValue < 0.0 -> LocalWeightMode.ASSISTED
                    weightValue == 0.0 && exerciseDetails?.supportsBodyweight == true -> LocalWeightMode.BODYWEIGHT
                    else -> LocalWeightMode.WEIGHTED
                }
            )
        }

        val trackingSpec = remember(exerciseDetails, unitSystem, activeMode) {
            resolveTrackingSpec(exerciseDetails, unitSystem, activeMode)
        }

        // Headers aligned with row columns
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.set_header),
                modifier = Modifier.width(36.dp),
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            if (showPrev) {
                Text(
                    stringResource(R.string.prev_header),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Spacer(Modifier.weight(1f))
            }

            val supportedModes = listOfNotNull(
                if (exerciseDetails?.supportsWeight == true) LocalWeightMode.WEIGHTED else null,
                if (exerciseDetails?.supportsBodyweight == true) LocalWeightMode.BODYWEIGHT else null,
                if (exerciseDetails?.supportsAssistance == true) LocalWeightMode.ASSISTED else null
            )
            val canToggleWeightMode = supportedModes.size > 1 && trackingSpec.slot1 == SetInputSlotType.WEIGHT

            val unitColor = when (activeMode) {
                LocalWeightMode.BODYWEIGHT -> Color(0xFF4CAF50)
                LocalWeightMode.ASSISTED -> Color(0xFFFF9800)
                LocalWeightMode.WEIGHTED -> Color(0xFF2196F3)
            }

            Text(
                text = trackingSpec.slot1Label,
                modifier = Modifier
                    .weight(1f)
                    .clickable(enabled = canToggleWeightMode) {
                        val nextMode = when (activeMode) {
                            LocalWeightMode.WEIGHTED -> if (exerciseDetails?.supportsBodyweight == true) LocalWeightMode.BODYWEIGHT else LocalWeightMode.ASSISTED
                            LocalWeightMode.BODYWEIGHT -> if (exerciseDetails?.supportsAssistance == true) LocalWeightMode.ASSISTED else LocalWeightMode.WEIGHTED
                            LocalWeightMode.ASSISTED -> if (exerciseDetails?.supportsWeight == true) LocalWeightMode.WEIGHTED else LocalWeightMode.BODYWEIGHT
                        }
                        activeMode = nextMode

                        val newSets = exercise.plannedSets.map { s ->
                            val currentAbs = if (s.targetWeight != null) abs(s.targetWeight) else null
                            val nextWeight = when (nextMode) {
                                LocalWeightMode.WEIGHTED -> currentAbs
                                LocalWeightMode.BODYWEIGHT -> 0.0
                                LocalWeightMode.ASSISTED -> if (currentAbs != null) -currentAbs else null
                            }
                            s.copy(targetWeight = nextWeight)
                        }
                        onUpdateExercise(exercise.copy(plannedSets = newSets))
                    },
                textAlign = TextAlign.Center,
                color = if (canToggleWeightMode) unitColor else MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )

            if (trackingSpec.slot2 != SetInputSlotType.NONE) {
                Text(
                    text = trackingSpec.slot2Label,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.width(40.dp))
        }

        Spacer(Modifier.height(8.dp))

        var normalSetCounter = 0
        exercise.plannedSets.forEachIndexed { setIndex, currentSet ->
            val label = when (currentSet.setType) {
                SetType.WARMUP -> stringResource(R.string.set_type_warmup_abbr)
                SetType.DROPSET -> {
                    normalSetCounter++
                    stringResource(R.string.set_type_dropset_abbr)
                }
                SetType.FAILURE -> {
                    normalSetCounter++
                    stringResource(R.string.set_type_failure_abbr)
                }
                SetType.NORMAL -> {
                    normalSetCounter++
                    normalSetCounter.toString()
                }
            }

            val isCompleted = setCompletionStatus?.let {
                it["e${exercise.exerciseId}s$setIndex"] ?: false
            } ?: false

            val prevSet = getPreviousSet?.invoke(setIndex)
            val prevText = if (prevSet != null) formatPreviousSet(prevSet, unitSystem) else "-"

            HevySetRow(
                label = label,
                plannedSet = currentSet,
                unitSystem = unitSystem,
                trackingSpec = trackingSpec,
                isBodyweightMode = activeMode == LocalWeightMode.BODYWEIGHT,
                isAssistedMode = activeMode == LocalWeightMode.ASSISTED,
                showPrev = showPrev,
                previousSetText = prevText,
                isCompleted = isCompleted,
                onTypeClick = { onShowTypePicker(setIndex) },
                onUpdateSet = { updated -> onUpdateSet(setIndex, updated) },
                onCompleted = onToggleCompletion?.let { { it(setIndex) } },
                onDelete = { onDeleteSet(setIndex) }
            )

            Spacer(Modifier.height(6.dp))
        }

        Spacer(Modifier.height(12.dp))
        TextButton(
            onClick = onAddSet,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(0.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.add_set), color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
        }
    }

    if (showStepDialog && onUpdateStepOverride != null) {
        var stepText by remember { mutableStateOf(minStepKg.toString().removeSuffix(".0")) }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showStepDialog = false },
            title = { Text("Exercise Minimum Step", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Set custom minimum step for ${exercise.exerciseName} (in kg):", fontSize = 14.sp)
                    Spacer(Modifier.height(8.dp))
                    BasicTextField(
                        value = stepText,
                        onValueChange = { stepText = it },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(8.dp))
                            .padding(12.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val parsed = stepText.replace(',', '.').toDoubleOrNull()
                        if (parsed != null && parsed > 0.0) {
                            onUpdateStepOverride(parsed)
                        }
                        showStepDialog = false
                    }
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showStepDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

enum class SetInputSlotType { WEIGHT, REPS, DURATION, DISTANCE, NONE }

data class TrackingSpec(
    val slot1: SetInputSlotType,
    val slot2: SetInputSlotType,
    val slot1Label: String,
    val slot2Label: String,
)

fun resolveTrackingSpec(
    exercise: Exercise?,
    unitSystem: String,
    activeMode: LocalWeightMode
): TrackingSpec {
    android.util.Log.d(
        "TrackingSpec",
        "id=${exercise?.id} dist=${exercise?.tracksDistance} dur=${exercise?.tracksDuration} " +
                "w=${exercise?.supportsWeight} bw=${exercise?.supportsBodyweight} as=${exercise?.supportsAssistance}"
    )
    val unitBase = if (unitSystem == "imperial") "LBS" else "KG"

    val tracksDuration = exercise?.tracksDuration == true
    val tracksDistance = exercise?.tracksDistance == true

    // Derived directly from the flags the exercise actually declares, so cardio
    // entries (supportsWeight/Bodyweight/Assistance all false) never fall into
    // the weight branch. Unknown exercise (null) keeps the old default: weight.
    val isWeight = exercise == null ||
            exercise.supportsWeight ||
            exercise.supportsBodyweight ||
            exercise.supportsAssistance

    return if (isWeight) {
        val weightLabel = when (activeMode) {
            LocalWeightMode.BODYWEIGHT -> "BW"
            LocalWeightMode.ASSISTED -> "-$unitBase"
            LocalWeightMode.WEIGHTED -> unitBase
        }
        val (slot2Type, slot2Label) = when {
            tracksDuration -> SetInputSlotType.DURATION to "TIME"
            tracksDistance -> SetInputSlotType.DISTANCE to "DIST"
            else -> SetInputSlotType.REPS to "REPS"
        }
        TrackingSpec(
            slot1 = SetInputSlotType.WEIGHT,
            slot2 = slot2Type,
            slot1Label = weightLabel,
            slot2Label = slot2Label
        )
    } else {
        val distLabel = if (unitSystem == "imperial") "MI" else "KM"
        when {
            tracksDistance && tracksDuration -> TrackingSpec(
                slot1 = SetInputSlotType.DISTANCE,
                slot2 = SetInputSlotType.DURATION,
                slot1Label = distLabel,
                slot2Label = "TIME"
            )
            tracksDistance -> TrackingSpec(
                slot1 = SetInputSlotType.NONE,
                slot2 = SetInputSlotType.DISTANCE,
                slot1Label = "",
                slot2Label = distLabel
            )
            tracksDuration -> TrackingSpec(
                slot1 = SetInputSlotType.NONE,
                slot2 = SetInputSlotType.DURATION,
                slot1Label = "",
                slot2Label = "TIME"
            )
            else -> TrackingSpec(
                slot1 = SetInputSlotType.NONE,
                slot2 = SetInputSlotType.REPS,
                slot1Label = "",
                slot2Label = "REPS"
            )
        }
    }
}

fun formatPreviousSet(
    prevSet: com.burnout.app.data.local.entity.PerformedSet,
    unitSystem: String
): String {
    val sys = if (unitSystem == "imperial") UnitSystem.IMPERIAL else UnitSystem.METRIC
    val weightPart = prevSet.weight?.takeIf { abs(it) > 0.0 }?.let {
        val w = WeightConverter.displayWeight(abs(it), sys)
        val unitStr = if (sys == UnitSystem.IMPERIAL) "lbs" else "kg"
        val prefix = if (it < 0.0) "-" else ""
        "$prefix${w.toString().removeSuffix(".0")}$unitStr"
    }

    val repsPart = prevSet.reps?.let { "${it} reps" }
    val durationPart = prevSet.durationInSeconds?.let { formatSecondsToInput(it) }
    val distPart = prevSet.distanceInKilometers?.let { "${it}km" }

    return when {
        weightPart != null && repsPart != null -> "$weightPart × ${prevSet.reps}"
        weightPart != null && durationPart != null -> "$weightPart × $durationPart"
        weightPart != null && distPart != null -> "$weightPart × $distPart"
        distPart != null && durationPart != null -> "$distPart in $durationPart"
        repsPart != null -> repsPart
        durationPart != null -> durationPart
        distPart != null -> distPart
        weightPart != null -> weightPart
        else -> "-"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HevySetRow(
    label: String,
    plannedSet: PlannedSet,
    unitSystem: String,
    trackingSpec: TrackingSpec,
    isBodyweightMode: Boolean,
    isAssistedMode: Boolean,
    showPrev: Boolean,
    onTypeClick: () -> Unit,
    onUpdateSet: (PlannedSet) -> Unit,
    previousSetText: String = "-",
    isCompleted: Boolean = false,
    onCompleted: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
) {
    val activeColor = when (plannedSet.setType) {
        SetType.WARMUP -> Color(0xFFFFA500)
        SetType.DROPSET -> Color(0xFFA020F0)
        SetType.FAILURE -> Color.Red
        else -> Color(0xFF0091FF)
    }

    val rowBg = if (isCompleted) Color(0xFF4CAF50).copy(alpha = 0.15f) else Color(0xFF131820)

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onDelete?.invoke()
                true
            } else {
                false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = onDelete != null && !isCompleted,
        backgroundContent = {
            val color = if (dismissState.targetValue == SwipeToDismissBoxValue.EndToStart) {
                MaterialTheme.colorScheme.errorContainer
            } else Color.Transparent

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp)
                    .clip(CircleShape)
                    .background(color)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = stringResource(R.string.delete_set_description),
                    tint = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .height(52.dp)
                .clip(CircleShape)
                .background(rowBg)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Set Indicator
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(activeColor.copy(alpha = 0.2f), CircleShape)
                    .border(1.5.dp, activeColor.copy(alpha = 0.5f), CircleShape)
                    .clickable(onClick = onTypeClick),
                contentAlignment = Alignment.Center
            ) {
                Text(label, color = activeColor, fontWeight = FontWeight.Bold)
            }

            // Prev Performance
            if (showPrev) {
                Text(
                    text = previousSetText,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 15.sp
                )
            } else {
                Spacer(Modifier.weight(1f))
            }

            // Slot 1
            InputSlotBox(
                slotType = trackingSpec.slot1,
                plannedSet = plannedSet,
                unitSystem = unitSystem,
                isCompleted = isCompleted,
                isBodyweightMode = isBodyweightMode,
                isAssistedMode = isAssistedMode,
                onUpdateSet = onUpdateSet,
                modifier = Modifier.weight(1f)
            )

            // Slot 2
            InputSlotBox(
                slotType = trackingSpec.slot2,
                plannedSet = plannedSet,
                unitSystem = unitSystem,
                isCompleted = isCompleted,
                isBodyweightMode = isBodyweightMode,
                isAssistedMode = isAssistedMode,
                onUpdateSet = onUpdateSet,
                modifier = Modifier.weight(1f)
            )

            // Action: Tick or Trash
            if (onCompleted != null) {
                val checkBg = if (isCompleted) Color(0xFF4CAF50) else Color(0xFF1C222B)
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(checkBg, CircleShape)
                        .clickable { onCompleted() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = stringResource(R.string.complete_set),
                        tint = if (isCompleted) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else if (onDelete != null) {
                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else {
                Spacer(Modifier.width(36.dp))
            }
        }
    }
}

@Composable
private fun InputSlotBox(
    slotType: SetInputSlotType,
    plannedSet: PlannedSet,
    unitSystem: String,
    isCompleted: Boolean,
    isBodyweightMode: Boolean,
    isAssistedMode: Boolean,
    onUpdateSet: (PlannedSet) -> Unit,
    modifier: Modifier = Modifier
) {
    when (slotType) {
        SetInputSlotType.WEIGHT -> WeightInputBox(
            enabled = !isCompleted,
            plannedSet = plannedSet,
            unitSystem = unitSystem,
            isBodyweightMode = isBodyweightMode,
            isAssistedMode = isAssistedMode,
            onUpdateSet = onUpdateSet,
            modifier = modifier
        )
        SetInputSlotType.REPS -> RepsInputBox(
            enabled = !isCompleted,
            targetReps = plannedSet.targetReps,
            onUpdateReps = { onUpdateSet(plannedSet.copy(targetReps = it)) },
            modifier = modifier
        )
        SetInputSlotType.DURATION -> DurationInputBox(
            enabled = !isCompleted,
            targetDurationInSeconds = plannedSet.targetDurationInSeconds,
            onUpdateDuration = { onUpdateSet(plannedSet.copy(targetDurationInSeconds = it)) },
            modifier = modifier
        )
        SetInputSlotType.DISTANCE -> DistanceInputBox(
            enabled = !isCompleted,
            targetDistanceInMeters = plannedSet.targetDistanceInMeters,
            unitSystem = unitSystem,
            onUpdateDistance = { onUpdateSet(plannedSet.copy(targetDistanceInMeters = it)) },
            modifier = modifier
        )
        SetInputSlotType.NONE -> Spacer(modifier = modifier)
    }
}

@Composable
fun WeightInputBox(
    enabled: Boolean,
    plannedSet: PlannedSet,
    unitSystem: String,
    isBodyweightMode: Boolean,
    isAssistedMode: Boolean,
    onUpdateSet: (PlannedSet) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .padding(horizontal = 4.dp)
            .height(40.dp)
            .background(
                if (!enabled) Color.Transparent else Color(0xFF1C222B),
                RoundedCornerShape(8.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isBodyweightMode) {
            Text(stringResource(R.string.weight_bw), color = Color(0xFF4CAF50), fontWeight = FontWeight.Bold)
        } else {
            val sys = remember(unitSystem) { if (unitSystem == "imperial") UnitSystem.IMPERIAL else UnitSystem.METRIC }
            var weightText by remember(plannedSet.targetWeight, unitSystem) {
                val initialText = when {
                    plannedSet.targetWeight == null -> ""
                    else -> {
                        val d = WeightConverter.displayWeight(abs(plannedSet.targetWeight), sys)
                        if (d % 1.0 == 0.0) d.toLong().toString() else d.toString()
                    }
                }
                mutableStateOf(initialText)
            }

            BasicTextField(
                enabled = enabled,
                value = weightText,
                onValueChange = { newValue ->
                    val normalized = newValue.replace(',', '.')
                    if (newValue.isEmpty()) {
                        weightText = ""
                        onUpdateSet(plannedSet.copy(targetWeight = null))
                    } else if (normalized.matches(Regex("""^\d*\.?\d*$"""))) {
                        weightText = newValue
                        val input = normalized.toDoubleOrNull()
                        if (input != null) {
                            val absoluteKg = WeightConverter.saveWeight(input, sys) ?: 0.0
                            val finalWeight = if (isAssistedMode) -absoluteKg else absoluteKg
                            onUpdateSet(plannedSet.copy(targetWeight = finalWeight))
                        }
                    }
                },
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = if (isAssistedMode) Color(0xFFFF9800) else Color(0xFF2196F3),
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold
                ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.onSurface),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun RepsInputBox(
    enabled: Boolean,
    targetReps: String?,
    onUpdateReps: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .padding(horizontal = 4.dp)
            .height(40.dp)
            .background(
                if (!enabled) Color.Transparent else Color(0xFF1C222B),
                RoundedCornerShape(8.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        BasicTextField(
            enabled = enabled,
            value = targetReps ?: "",
            onValueChange = { newValue ->
                onUpdateReps(if (newValue.isEmpty()) null else newValue)
            },
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold
            ),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.onSurface),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun DurationInputBox(
    enabled: Boolean,
    targetDurationInSeconds: Int?,
    onUpdateDuration: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    var textState by remember(targetDurationInSeconds) {
        val text = if (targetDurationInSeconds == null || targetDurationInSeconds <= 0) "" else formatSecondsToInput(targetDurationInSeconds)
        mutableStateOf(text)
    }

    Box(
        modifier = modifier
            .padding(horizontal = 4.dp)
            .height(40.dp)
            .background(
                if (!enabled) Color.Transparent else Color(0xFF1C222B),
                RoundedCornerShape(8.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        BasicTextField(
            enabled = enabled,
            value = textState,
            onValueChange = { newValue ->
                val normalized = newValue.replace(',', ':').replace('.', ':')
                if (newValue.isEmpty()) {
                    textState = ""
                    onUpdateDuration(null)
                } else if (normalized.matches(Regex("""^\d*:?\d*$"""))) {
                    textState = newValue
                    val parsedSeconds = parseDurationToSeconds(normalized)
                    if (parsedSeconds != null) {
                        onUpdateDuration(parsedSeconds)
                    }
                }
            },
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold
            ),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.onSurface),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

fun formatSecondsToInput(seconds: Int): String {
    if (seconds < 60) return seconds.toString()
    val mins = seconds / 60
    val secs = seconds % 60
    return "%d:%02d".format(mins, secs)
}

fun parseDurationToSeconds(input: String): Int? {
    if (input.isEmpty()) return null
    if (input.contains(":")) {
        val parts = input.split(":")
        if (parts.size == 2) {
            val mins = parts[0].toIntOrNull() ?: 0
            val secs = parts[1].toIntOrNull() ?: 0
            return mins * 60 + secs
        }
    }
    return input.toIntOrNull()
}

@Composable
fun DistanceInputBox(
    enabled: Boolean,
    targetDistanceInMeters: Int?,
    unitSystem: String,
    onUpdateDistance: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    val isImperial = unitSystem == "imperial"
    var textState by remember(targetDistanceInMeters, unitSystem) {
        val text = when {
            targetDistanceInMeters == null || targetDistanceInMeters <= 0 -> ""
            isImperial -> {
                val miles = targetDistanceInMeters / 1609.34
                if (miles % 1.0 == 0.0) miles.toLong().toString() else String.format(java.util.Locale.US, "%.2f", miles).removeSuffix(".00")
            }
            else -> {
                val km = targetDistanceInMeters / 1000.0
                if (km % 1.0 == 0.0) km.toLong().toString() else String.format(java.util.Locale.US, "%.2f", km).removeSuffix(".00")
            }
        }
        mutableStateOf(text)
    }

    Box(
        modifier = modifier
            .padding(horizontal = 4.dp)
            .height(40.dp)
            .background(
                if (!enabled) Color.Transparent else Color(0xFF1C222B),
                RoundedCornerShape(8.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        BasicTextField(
            enabled = enabled,
            value = textState,
            onValueChange = { newValue ->
                val normalized = newValue.replace(',', '.')
                if (newValue.isEmpty()) {
                    textState = ""
                    onUpdateDistance(null)
                } else if (normalized.matches(Regex("""^\d*\.?\d*$"""))) {
                    textState = newValue
                    val parsed = normalized.toDoubleOrNull()
                    if (parsed != null) {
                        val meters = if (isImperial) (parsed * 1609.34).toInt() else (parsed * 1000.0).toInt()
                        onUpdateDistance(meters)
                    }
                }
            },
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold
            ),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.onSurface),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}