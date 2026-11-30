package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.example.R
import com.example.core.storage.StudentPreferences
import com.example.core.util.AchievementCelebrationEvent
import com.example.core.util.AchievementCelebrationManager
import com.example.ui.theme.*
import kotlinx.coroutines.delay

/**
 * Full-screen Lottie-powered celebration overlay triggered immediately whenever
 * a student unlocks a new badge or achieves a new study level.
 */
@Composable
fun AchievementLottieOverlay(
    modifier: Modifier = Modifier
) {
    val activeEvent by AchievementCelebrationManager.currentEvent.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(activeEvent) {
        if (activeEvent != null) {
            if (StudentPreferences.isHapticEnabled(context)) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            delay(4600L)
            AchievementCelebrationManager.dismissCurrent()
        }
    }

    AnimatedVisibility(
        visible = activeEvent != null,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        val event = activeEvent ?: return@AnimatedVisibility

        val isLevelUp = event is AchievementCelebrationEvent.LevelUp
        val accentColor = if (isLevelUp) NexoraPurple else NexoraGold
        val secondaryAccent = if (isLevelUp) NexoraCyan else NexoraElectricBlue

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.58f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { AchievementCelebrationManager.dismissCurrent() }
                )
                .padding(horizontal = 24.dp)
                .testTag("achievement_lottie_overlay"),
            contentAlignment = Alignment.Center
        ) {
            key(event) {
                val rawRes = if (isLevelUp) R.raw.lottie_level_up else R.raw.lottie_badge_unlock
                val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(rawRes))
                val lottieProgress by animateLottieCompositionAsState(
                    composition = composition,
                    isPlaying = true,
                    iterations = 2,
                    restartOnPlay = true
                )

                var emblemVisible by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { emblemVisible = true }
                val emblemScale by animateFloatAsState(
                    targetValue = if (emblemVisible) 1f else 0.45f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "celebrationEmblemScale"
                )

                AnimatedVisibility(
                    visible = true,
                    enter = scaleIn(
                        initialScale = 0.85f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    ) + fadeIn(),
                    exit = scaleOut(targetScale = 0.9f) + fadeOut()
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 360.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {}
                            ),
                        shape = RoundedCornerShape(28.dp),
                        color = NexoraSurface,
                        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.55f)),
                        shadowElevation = 24.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            accentColor.copy(alpha = 0.12f),
                                            NexoraSurface,
                                            NexoraSurface
                                        )
                                    )
                                )
                                .padding(horizontal = 24.dp, vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Lottie Burst + Center Emblem
                            Box(
                                modifier = Modifier.size(196.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                LottieAnimation(
                                    composition = composition,
                                    progress = { lottieProgress },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("achievement_lottie_animation")
                                )

                                Box(
                                    modifier = Modifier
                                        .scale(emblemScale)
                                        .size(86.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(
                                                colors = listOf(
                                                    accentColor.copy(alpha = 0.28f),
                                                    secondaryAccent.copy(alpha = 0.22f)
                                                )
                                            )
                                        )
                                        .border(2.5.dp, accentColor, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val emoji = when (event) {
                                        is AchievementCelebrationEvent.BadgeUnlocked -> event.badge.iconEmoji
                                        is AchievementCelebrationEvent.LevelUp -> event.emoji
                                    }
                                    Text(
                                        text = emoji,
                                        fontSize = 38.sp
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            // Category Tag Pill
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = accentColor.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = if (isLevelUp) "LEVEL UP!" else "BADGE UNLOCKED",
                                    color = accentColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.2.sp,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            val titleText = when (event) {
                                is AchievementCelebrationEvent.BadgeUnlocked -> event.badge.title
                                is AchievementCelebrationEvent.LevelUp -> "Level ${event.newLevel} • ${event.rankTitle}"
                            }
                            val subtitleText = when (event) {
                                is AchievementCelebrationEvent.BadgeUnlocked -> event.badge.description
                                is AchievementCelebrationEvent.LevelUp -> event.perkSummary
                            }
                            val bonusPoints = when (event) {
                                is AchievementCelebrationEvent.BadgeUnlocked -> event.bonusPoints
                                is AchievementCelebrationEvent.LevelUp -> event.bonusPoints
                            }

                            Text(
                                text = titleText,
                                color = NexoraTextPrimary,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.testTag("achievement_celebration_title")
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = subtitleText,
                                color = NexoraTextSecondary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                lineHeight = 19.sp
                            )

                            if (bonusPoints > 0) {
                                Spacer(modifier = Modifier.height(14.dp))
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = NexoraSuccess.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, NexoraSuccess.copy(alpha = 0.35f))
                                ) {
                                    Text(
                                        text = "+$bonusPoints Bonus XP Earned ✨",
                                        color = NexoraSuccess,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(20.dp))

                            Button(
                                onClick = { AchievementCelebrationManager.dismissCurrent() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("achievement_celebration_dismiss_button"),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accentColor,
                                    contentColor = if (isLevelUp) Color.White else Color(0xFF1A1400)
                                )
                            ) {
                                Text(
                                    text = "Awesome!",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
