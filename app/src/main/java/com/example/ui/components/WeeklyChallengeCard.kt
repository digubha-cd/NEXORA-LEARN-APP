package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.repository.LocalStudentProfileRepository
import com.example.core.repository.StudyPlannerRepository
import com.example.core.util.XpPopupManager
import com.example.ui.theme.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch

@Composable
fun WeeklyChallengeCard(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val tasks by StudyPlannerRepository.tasks.collectAsStateWithLifecycle()
    
    // Calculate completed tasks this week
    val completedThisWeek = remember(tasks) {
        tasks.count { task ->
            task.isCompleted && task.completedAt != null && run {
                val compDate = java.time.Instant.ofEpochMilli(task.completedAt!!)
                    .atZone(com.example.core.util.IstTimeUtil.IST_ZONE_ID)
                    .toLocalDate()
                val today = java.time.LocalDate.now(com.example.core.util.IstTimeUtil.IST_ZONE_ID)
                val startOfWeek = today.with(java.time.DayOfWeek.MONDAY)
                !compDate.isBefore(startOfWeek) && !compDate.isAfter(today)
            }
        }
    }

    val targetCount = 5
    val progress = (completedThisWeek.toFloat() / targetCount).coerceIn(0f, 1f)
    val isCompleted = completedThisWeek >= targetCount

    var claimed by remember { mutableStateOf(false) }

    NexoraCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 22.dp,
        contentPadding = 18.dp,
        borderColor = NexoraPurple.copy(alpha = 0.5f),
        containerColor = NexoraSurface
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .background(NexoraPurple.copy(alpha = 0.2f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = null,
                            tint = NexoraPurple,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Weekly Study Challenge 🏆",
                            color = NexoraTextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Complete 5 Study Tasks this week",
                            color = NexoraTextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
                
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = NexoraPurple.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = "+50 XP",
                        color = NexoraPurple,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Progress: $completedThisWeek / $targetCount Tasks",
                        color = NexoraTextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${(progress * 100).toInt()}%",
                        color = NexoraCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = NexoraPurple,
                    trackColor = NexoraSurfaceVariant
                )
            }

            Button(
                onClick = {
                    if (isCompleted && !claimed) {
                        claimed = true
                        coroutineScope.launch {
                            val effectiveUserId = "local_student"
                            LocalStudentProfileRepository(context).awardPointsIdempotent(
                                userId = effectiveUserId,
                                actionKey = "weekly_challenge_reward",
                                pointsToAward = 50
                            )
                            XpPopupManager.trigger("Weekly Challenge Completed!", 50)
                        }
                    }
                },
                enabled = isCompleted && !claimed,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NexoraPurple,
                    disabledContainerColor = NexoraSurfaceVariant
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = if (claimed) "Claimed 🎉" else if (isCompleted) "Claim +50 XP Reward" else "In Progress (Complete Tasks)",
                    fontWeight = FontWeight.Bold,
                    color = if (isCompleted && !claimed) Color.White else NexoraTextSecondary
                )
            }
        }
    }
}
