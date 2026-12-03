package com.burnout.app.ui.profile.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import com.burnout.app.R
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.core.designsystem.theme.withExpressiveFlex

/**
 * One card in the horizontally-scrolling "Pantheon" list — shows a lift's
 * personal record, or a locked state if there isn't one yet.
 * Port of god_card.dart, including the alternating asymmetric corner radius.
 */
@Composable
fun GodCard(
    godName: String,
    liftName: String,
    weight: Any,
    unitString: String,
    color: Color,
    icon: ImageVector,
    index: Int,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        label = "god_card_scale"
    )

    val scheme = MaterialTheme.colorScheme
    val container = lerp(scheme.surfaceContainerHigh, color, 0.18f)
    val accent = lerp(scheme.onSurface, color, 0.55f) // keeps contrast readable

    Surface(
        onClick = onTap,
        interactionSource = interaction,
        shape = RoundedCornerShape(28.dp),
        color = container,
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { scaleX = scale; scaleY = scale }
    ) {
        Box {
            // Watermark
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color.copy(alpha = 0.14f),
                modifier = Modifier
                    .size(128.dp)
                    .align(Alignment.BottomEnd)
                    .offset(x = 30.dp, y = 26.dp)
                    .rotate(-14f)
            )

            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(shape = CircleShape, color = color.copy(alpha = 0.24f), modifier = Modifier.size(40.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(icon, null, tint = accent, modifier = Modifier.size(22.dp))
                        }
                    }
                    Text(
                        text = (index + 1).toRoman(), // I, II, III...
                        style = MaterialTheme.typography.labelLarge,
                        color = accent.copy(alpha = 0.7f)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = godName,
                        style = MaterialTheme.typography.titleSmall,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = String.format("%.2f", weight),
                            style = MaterialTheme.typography.displaySmall.withExpressiveFlex(
                                weight = 800, width = 120f, round = 100f
                            ),
                            color = accent,
                            maxLines = 1
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = unitString,
                            style = MaterialTheme.typography.labelLarge,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                    Surface(shape = CircleShape, color = color.copy(alpha = 0.2f)) {
                        Text(
                            text = liftName,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun Int.toRoman(): String = listOf(
    1000 to "M", 900 to "CM", 500 to "D", 400 to "CD", 100 to "C", 90 to "XC",
    50 to "L", 40 to "XL", 10 to "X", 9 to "IX", 5 to "V", 4 to "IV", 1 to "I"
).fold(this to "") { (n, s), (v, r) -> var x = n; var out = s; while (x >= v) { out += r; x -= v }; x to out }.second