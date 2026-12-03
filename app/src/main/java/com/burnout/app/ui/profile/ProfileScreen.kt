package com.burnout.app.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.burnout.app.R
import com.burnout.app.data.datastore.FeatureToggles
import com.burnout.app.data.pantheonGods
import com.burnout.app.domain.service.LaborsService
import com.burnout.app.ui.profile.components.GodCard
import com.burnout.app.ui.viewmodel.WorkoutViewModel
import com.burnout.app.util.UnitSystem
import com.burnout.app.util.WeightConverter
import com.core.designsystem.components.GroupedActionRow
import com.core.designsystem.components.HorizontalGroupedShape
import com.core.designsystem.components.StatTile
import com.core.designsystem.components.rememberGroupedRowShape
import com.core.designsystem.theme.AppTheme
import com.core.designsystem.theme.withExpressiveFlex

/**
 * Profile tab. Shared "suite skeleton":
 *   1. Stat card            (same in every app)
 *   2. Achievements slot    (workout app: Pantheon, habit app: milestones)
 *   3. Quick actions        (same pattern in every app)
 * followed by the support / app-info footer.
 */

private data class QuickActionItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val iconColor: Color,
    val containerColor: Color,
    val onClick: () -> Unit,
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ProfileScreen(
    workoutViewModel: WorkoutViewModel,
    onNavigateToHistory: () -> Unit,
    onNavigateToStrengthProgress: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onOpenStrengthLevel: () -> Unit,
    features: FeatureToggles,
    unitSystem: String,
    bottomPadding: Dp = 0.dp,
) {
    val uiState by workoutViewModel.uiState.collectAsState()

    val colors = MaterialTheme.colorScheme

    val quickActions = remember(
        colors,
        onNavigateToHistory,
        onNavigateToStrengthProgress,
        onNavigateToSettings,
    ) {
        listOf(
            QuickActionItem(
                title = "Workout history",
                subtitle = "View your past workout sessions",
                icon = Icons.Rounded.History,
                iconColor = colors.primary,
                containerColor = colors.primaryContainer,
                onClick = onNavigateToHistory,
            ),
            QuickActionItem(
                title = "Strength progress",
                subtitle = "Track every lift over time",
                icon = Icons.AutoMirrored.Rounded.TrendingUp,
                iconColor = colors.secondary,
                containerColor = colors.secondaryContainer,
                onClick = onNavigateToStrengthProgress,
            ),
            QuickActionItem(
                title = "Settings",
                subtitle = "Customize appearance, reminders, and data",
                icon = Icons.Rounded.Settings,
                iconColor = colors.tertiary,
                containerColor = colors.tertiaryContainer,
                onClick = onNavigateToSettings,
            ),
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 16.dp,
            bottom = 16.dp + bottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        // --- 1. STAT CARD ---
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(AppTheme.radiusXL),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(28.dp),
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = stringResource(R.string.your_progress),
                                    style = MaterialTheme.typography.titleLarge.withExpressiveFlex(
                                        weight = 750,
                                        width = 115f,
                                        round = 100f,
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = stringResource(R.string.keep_progressing),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    val stats = remember(
                        uiState.routines.size,
                        uiState.completedLaborCount,
                        uiState.workoutSessions.size,
                        features.labors,
                    ) {
                        buildList {
                            add(
                                Triple(
                                    uiState.routines.size.toString(),
                                    R.string.total_workouts,
                                    Icons.AutoMirrored.Rounded.ListAlt,
                                ),
                            )
                            if (features.labors) {
                                add(
                                    Triple(
                                        "${uiState.completedLaborCount}/${LaborsService.TOTAL_LABOR_COUNT}",
                                        R.string.labors_label,
                                        Icons.Rounded.Shield,
                                    ),
                                )
                            }
                            add(
                                Triple(
                                    uiState.workoutSessions.size.toString(),
                                    R.string.total_completions,
                                    Icons.Rounded.CheckCircle,
                                ),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        stats.forEachIndexed { index, (value, labelRes, icon) ->
                            StatTile(
                                modifier = Modifier.weight(1f),
                                label = stringResource(labelRes),
                                value = value,
                                icon = icon,
                                shape = HorizontalGroupedShape(
                                    index = index,
                                    count = stats.size,
                                    outerRadius = 32.dp,
                                    innerRadius = 8.dp,
                                ),
                            )
                        }
                    }
                }
            }
        }

        // --- 2. ACHIEVEMENTS SLOT: THE PANTHEON ---
        if (features.godsEnabled) {
            item {
                PantheonSection(
                    gods = features.gods,
                    unitSystem = if (unitSystem == "imperial") UnitSystem.IMPERIAL else UnitSystem.METRIC,
                    personalRecord = { lift -> workoutViewModel.getPersonalRecord(lift) },
                    onOpenStrengthLevel = onOpenStrengthLevel,
                )
            }
        }

        // --- 3. QUICK ACTIONS ---
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.quick_actions),
                    style = MaterialTheme.typography.titleLarge.withExpressiveFlex(
                        weight = 750,
                        width = 115f,
                        round = 100f,
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    val localizedActions = listOf(
                        QuickActionItem(
                            title = stringResource(R.string.workout_history),
                            subtitle = stringResource(R.string.view_completed_sessions),
                            icon = Icons.Rounded.History,
                            iconColor = colors.primary,
                            containerColor = colors.primaryContainer,
                            onClick = onNavigateToHistory,
                        ),
                        QuickActionItem(
                            title = stringResource(R.string.strength_progress),
                            subtitle = stringResource(R.string.strength_progress_subtitle),
                            icon = Icons.AutoMirrored.Rounded.TrendingUp,
                            iconColor = colors.secondary,
                            containerColor = colors.secondaryContainer,
                            onClick = onNavigateToStrengthProgress,
                        ),
                        QuickActionItem(
                            title = stringResource(R.string.settings),
                            subtitle = stringResource(R.string.customize_preferences),
                            icon = Icons.Rounded.Settings,
                            iconColor = colors.tertiary,
                            containerColor = colors.tertiaryContainer,
                            onClick = onNavigateToSettings,
                        ),
                    )

                    localizedActions.forEachIndexed { index, action ->
                        val shape = rememberGroupedRowShape(
                            index = index,
                            count = localizedActions.size,
                            outerRadius = AppTheme.radiusXL,
                            innerRadius = 6.dp,
                        )
                        val iconShape = MaterialShapes.Cookie9Sided.toShape()

                        GroupedActionRow(
                            title = action.title,
                            subtitle = action.subtitle,
                            icon = action.icon,
                            iconColor = action.iconColor,
                            iconShape = iconShape,
                            containerColor = action.containerColor,
                            shape = shape,
                            onClick = action.onClick,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PantheonSection(
    gods: String,
    unitSystem: UnitSystem,
    personalRecord: (String) -> Double,
    onOpenStrengthLevel: () -> Unit,
) {
    val weightUnitString = if (unitSystem == UnitSystem.METRIC) "kg" else "lbs"

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.pantheon),
                    style = MaterialTheme.typography.titleLarge.withExpressiveFlex(
                        weight = 800,
                        width = 140f,
                        round = 100f,
                    ),
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    stringResource(R.string.legendary_feats),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                )
            }
            FilledTonalIconButton(
                onClick = onOpenStrengthLevel,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
            ) {
                Icon(Icons.Rounded.ChevronRight, contentDescription = stringResource(R.string.legendary_feats_title))
            }
        }
        Spacer(Modifier.height(12.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(pantheonGods.size) { index ->
                val god = pantheonGods[index]
                val godName = when (gods) {
                    "gods" -> stringResource(god.godRes)
                    "goddesses" -> stringResource(god.goddessRes)
                    else -> stringResource(god.bothRes)
                }
                GodCard(
                    godName = godName,
                    liftName = god.lift.uppercase(),
                    weight = WeightConverter.displayWeight(personalRecord(god.lift), unitSystem),
                    unitString = weightUnitString,
                    color = god.color,
                    icon = god.icon,
                    index = index,
                    onTap = onOpenStrengthLevel,
                )
            }
        }
    }
}