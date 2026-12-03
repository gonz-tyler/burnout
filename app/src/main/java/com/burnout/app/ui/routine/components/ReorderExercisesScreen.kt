package com.burnout.app.ui.routine.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.burnout.app.R
import com.burnout.app.data.local.entity.RoutineExercise
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Full-screen page that shows the exercises as a reorderable list.
 * Nothing is applied to the caller until Save is tapped.
 *
 * Used by both CreateEditRoutineScreen and ActiveWorkoutScreen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReorderExercisesScreen(
    exercises: List<RoutineExercise>,
    onSave: (List<RoutineExercise>) -> Unit,
    onNavigateBack: () -> Unit
) {
    BackHandler(onBack = onNavigateBack)

    val working = remember {
        mutableStateListOf<RoutineExercise>().apply { addAll(exercises) }
    }
    val listState = rememberLazyListState()
    val dragDropState = rememberDragDropState(listState) { from, to ->
        working.add(to, working.removeAt(from))
    }

    Scaffold(
        // Swallows touches so nothing underneath the page can be hit while it's open
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {},
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        stringResource(R.string.reorder_exercises_title),
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.reorder_close))
                    }
                },
                actions = {
                    FilledTonalButton(onClick = { onSave(working.toList()) }) {
                        Text(stringResource(R.string.reorder_save), fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(8.dp))
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(
                items = working,
                key = { _, item -> item.exerciseId }
            ) { index, exercise ->
                DraggableItem(dragDropState = dragDropState, index = index) { isDragging ->
                    ReorderRow(
                        position = index + 1,
                        exercise = exercise,
                        isDragging = isDragging,
                        dragDropState = dragDropState,
                        index = index
                    )
                }
            }
        }
    }
}

@Composable
private fun ReorderRow(
    position: Int,
    exercise: RoutineExercise,
    isDragging: Boolean,
    dragDropState: DragDropState,
    index: Int
) {
    val haptics = LocalHapticFeedback.current
    val currentIndex by rememberUpdatedState(index)
    val elevation by animateDpAsState(if (isDragging) 10.dp else 0.dp, label = "reorderElevation")

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (isDragging) MaterialTheme.colorScheme.surfaceContainerHighest
        else MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = elevation
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = position.toString(),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = exercise.exerciseName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = pluralStringResource(
                        R.plurals.reorder_sets_count,
                        exercise.plannedSets.size,
                        exercise.plannedSets.size
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Drag handle: only this area starts a drag, so the list still scrolls normally
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .pointerInput(dragDropState) {
                        detectDragGestures(
                            onDragStart = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                dragDropState.onDragStart(currentIndex)
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragDropState.onDrag(dragAmount.y)
                            },
                            onDragEnd = { dragDropState.onDragEnd() },
                            onDragCancel = { dragDropState.onDragEnd() }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.DragHandle,
                    contentDescription = stringResource(R.string.reorder),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Drag & drop plumbing
// ---------------------------------------------------------------------------------------------

@Composable
private fun rememberDragDropState(
    lazyListState: LazyListState,
    onMove: (fromIndex: Int, toIndex: Int) -> Unit
): DragDropState {
    val scope = rememberCoroutineScope()
    val currentOnMove by rememberUpdatedState(onMove)
    return remember(lazyListState) {
        DragDropState(lazyListState, scope) { from, to -> currentOnMove(from, to) }
    }
}

@Composable
private fun LazyItemScope.DraggableItem(
    dragDropState: DragDropState,
    index: Int,
    content: @Composable (isDragging: Boolean) -> Unit
) {
    val dragging = index == dragDropState.draggingItemIndex
    val settling = index == dragDropState.settlingItemIndex

    val modifier = when {
        dragging -> Modifier
            .zIndex(1f)
            .graphicsLayer { translationY = dragDropState.draggingItemOffset }
        settling -> Modifier
            .zIndex(1f)
            .graphicsLayer { translationY = dragDropState.settleOffset.value }
        else -> Modifier.animateItem()
    }
    Box(modifier) { content(dragging) }
}

@Stable
private class DragDropState(
    val state: LazyListState,
    private val scope: CoroutineScope,
    private val onMove: (Int, Int) -> Unit
) {
    var draggingItemIndex by mutableStateOf<Int?>(null)
        private set
    var settlingItemIndex by mutableStateOf<Int?>(null)
        private set

    val settleOffset = Animatable(0f)

    private var draggedDistance by mutableFloatStateOf(0f)
    private var draggingItemInitialOffset by mutableIntStateOf(0)
    private var autoScrollJob: Job? = null

    private val draggingItemLayoutInfo: LazyListItemInfo?
        get() = state.layoutInfo.visibleItemsInfo.firstOrNull { it.index == draggingItemIndex }

    /** How far the dragged row must be translated from its current slot to sit under the finger. */
    val draggingItemOffset: Float
        get() = draggingItemLayoutInfo
            ?.let { draggingItemInitialOffset + draggedDistance - it.offset }
            ?: 0f

    fun onDragStart(index: Int) {
        val info = state.layoutInfo.visibleItemsInfo.firstOrNull { it.index == index } ?: return
        settlingItemIndex = null
        draggingItemIndex = index
        draggingItemInitialOffset = info.offset
        draggedDistance = 0f
    }

    fun onDrag(deltaY: Float) {
        draggedDistance += deltaY

        val dragging = draggingItemLayoutInfo ?: return
        val start = dragging.offset + draggingItemOffset
        val end = start + dragging.size
        val middle = start + dragging.size / 2f

        val target = state.layoutInfo.visibleItemsInfo.firstOrNull { item ->
            item.index != dragging.index &&
                    middle.toInt() in item.offset until (item.offset + item.size)
        }

        if (target != null) {
            // Keeps the list from jumping when the first visible item is the one being swapped
            if (dragging.index == state.firstVisibleItemIndex || target.index == state.firstVisibleItemIndex) {
                state.requestScrollToItem(state.firstVisibleItemIndex, state.firstVisibleItemScrollOffset)
            }
            onMove(dragging.index, target.index)
            draggingItemIndex = target.index
        }

        maybeAutoScroll(start, end)
    }

    fun onDragEnd() {
        val index = draggingItemIndex ?: return
        val releasedAt = draggingItemOffset
        autoScrollJob?.cancel()
        draggingItemIndex = null
        draggedDistance = 0f
        settlingItemIndex = index

        // Glide the row from where the finger let go into its final slot
        scope.launch {
            settleOffset.snapTo(releasedAt)
            settleOffset.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
            if (settlingItemIndex == index) settlingItemIndex = null
        }
    }

    private fun maybeAutoScroll(start: Float, end: Float) {
        if (autoScrollJob?.isActive == true) return
        val info = state.layoutInfo
        val edge = 96f
        val step = when {
            end > info.viewportEndOffset - edge -> 28f
            start < info.viewportStartOffset + edge -> -28f
            else -> 0f
        }
        if (step != 0f) {
            autoScrollJob = scope.launch { state.scrollBy(step) }
        }
    }
}