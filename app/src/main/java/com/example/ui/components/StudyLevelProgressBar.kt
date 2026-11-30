package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.util.StudyLevelCalculator
import com.example.core.util.StudyLevelProgress
import com.example.ui.theme.NexoraCyan
import com.example.ui.theme.NexoraElectricBlue
import com.example.ui.theme.NexoraEmerald
import com.example.ui.theme.NexoraGold
import com.example.ui.theme.NexoraPurple
import com.example.ui.theme.NexoraSurface
import com.example.ui.theme.NexoraSurfaceVariant
import com.example.ui.theme.NexoraTextMuted
import com.example.ui.theme.NexoraTextPrimary
import com.example.ui.theme.NexoraTextSecondary
import java.text.NumberFormat
import java.util.Locale

/**
 * Gamified Level-Progression Bar displayed at the top of the Home Screen.
 * Tracks cumulative student study hours and unified study points against experience levels.
 */
@Composable
fun StudyLevelProgressBar(
    levelProgress: StudyLevelProgress,
    totalPoints: Int = 0,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = levelProgress.progressFraction.coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "StudyLevelBarProgress"
    )

    val (primaryAccent, secondaryAccent, tierIcon) = when {
        levelProgress.level >= 8 -> Triple(NexoraGold, NexoraPurple, Icons.Filled.WorkspacePremium)
        levelProgress.level >= 5 -> Triple(NexoraPurple, NexoraCyan, Icons.Filled.AutoAwesome)
        levelProgress.level >= 3 -> Triple(NexoraElectricBlue, NexoraCyan, Icons.Filled.Bolt)
        else -> Triple(NexoraCyan, NexoraEmerald, Icons.Filled.AutoAwesome)
    }

    val currentHoursLabel = StudyLevelCalculator.formatHours(levelProgress.totalStudyHours)
    val nextTargetLabel = StudyLevelCalculator.formatHours(levelProgress.nextLevelTargetHours)
    val remainingLabel = StudyLevelCalculator.formatHours(levelProgress.hoursRemainingToNextLevel)
    val pointsFormatted = NumberFormat.getIntegerInstance(Locale.US).format(totalPoints)
    val xpFormatted = NumberFormat.getIntegerInstance(Locale.US).format(levelProgress.totalXp)
    val percentInt = (levelProgress.progressFraction * 100).toInt()

    val accessibilitySummary = stringResource(
        R.string.level_progress_accessibility,
        levelProgress.level,
        levelProgress.rankTitle,
        currentHoursLabel,
        nextTargetLabel,
        pointsFormatted
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .semantics { contentDescription = accessibilitySummary }
            .testTag("home_level_progress_bar"),
        color = NexoraSurface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, primaryAccent.copy(alpha = 0.35f)),
        shadowElevation = 2.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            primaryAccent.copy(alpha = 0.12f),
                            NexoraSurface,
                            secondaryAccent.copy(alpha = 0.08f)
                        )
                    )
                )
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Top Row: Level Crest + Rank Title + Points & Hours Pills + Chevron
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Glowing Level Crest
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .background(
                                    brush = Brush.linearGradient(
                                        colors = listOf(primaryAccent, secondaryAccent)
                                    ),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .border(
                                    width = 1.dp,
                                    color = Color.White.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .testTag("home_level_badge"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.level_badge_prefix),
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp,
                                    lineHeight = 9.sp
                                )
                                Text(
                                    text = "${levelProgress.level}",
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black,
                                    lineHeight = 16.sp
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = tierIcon,
                                    contentDescription = null,
                                    tint = primaryAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = levelProgress.rankTitle,
                                    color = NexoraTextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("home_level_title")
                                )
                            }
                            Text(
                                text = stringResource(R.string.level_xp_caption, xpFormatted, percentInt),
                                color = NexoraTextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Unified Points Badge + Study Hours Ratio Pill + Arrow
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            color = NexoraGold.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, NexoraGold.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = null,
                                    tint = NexoraGold,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = stringResource(R.string.level_points_pill, pointsFormatted),
                                    color = NexoraTextPrimary,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.testTag("home_level_points_text")
                                )
                            }
                        }

                        Surface(
                            color = primaryAccent.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, primaryAccent.copy(alpha = 0.3f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Schedule,
                                    contentDescription = null,
                                    tint = primaryAccent,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "$currentHoursLabel/$nextTargetLabel",
                                    color = NexoraTextPrimary,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.testTag("home_level_hours_text")
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.view_achievements_action),
                            tint = NexoraTextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Gamified Gradient Progression Track with Milestone Ticks
                val trackColor = NexoraSurfaceVariant
                val tickColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(CircleShape)
                        .testTag("home_level_track")
                ) {
                    val corner = CornerRadius(size.height / 2f, size.height / 2f)

                    // Base track
                    drawRoundRect(
                        color = trackColor,
                        size = size,
                        cornerRadius = corner
                    )

                    // Filled experience bar
                    val clampedWidth = if (animatedProgress > 0f) {
                        (size.width * animatedProgress).coerceAtLeast(size.height)
                    } else {
                        0f
                    }

                    if (clampedWidth > 0f) {
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(primaryAccent, secondaryAccent)
                            ),
                            size = Size(clampedWidth, size.height),
                            cornerRadius = corner
                        )

                        // Subtle bright tip highlight
                        val tipRadius = (size.height * 0.28f)
                        drawCircle(
                            color = Color.White.copy(alpha = 0.7f),
                            radius = tipRadius,
                            center = Offset(
                                x = (clampedWidth - size.height * 0.45f).coerceAtLeast(tipRadius),
                                y = size.height / 2f
                            )
                        )
                    }

                    // Quarter-level milestone divider ticks (25%, 50%, 75%)
                    val tickPositions = listOf(0.25f, 0.5f, 0.75f)
                    tickPositions.forEach { ratio ->
                        val x = size.width * ratio
                        drawLine(
                            color = tickColor,
                            start = Offset(x, size.height * 0.22f),
                            end = Offset(x, size.height * 0.78f),
                            strokeWidth = 1.5.dp.toPx()
                        )
                    }
                }

                // Bottom Footer Row: Study hours logged & next level bonus reward
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(
                            R.string.level_study_hours_logged,
                            currentHoursLabel
                        ),
                        color = NexoraTextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )

                    Text(
                        text = stringResource(
                            R.string.level_next_reward_hint,
                            remainingLabel,
                            levelProgress.level + 1,
                            levelProgress.nextLevelBonusPoints
                        ),
                        color = primaryAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("home_level_remaining_text")
                    )
                }
            }
        }
    }
}
