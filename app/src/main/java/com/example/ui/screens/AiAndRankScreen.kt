package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.model.StudentProfile
import com.example.core.repository.LocalStudentProfileRepository
import com.example.ui.components.NexoraCard
import com.example.ui.components.ExamCountdownWidget
import com.example.ui.components.DailyStudyTipsCard
import com.example.ui.components.WeeklyChallengeCard
import com.example.ui.theme.*

@Composable
fun AiAndRankScreen(
    onOpenAiChat: () -> Unit,
    onOpenLeaderboardFull: () -> Unit,
    onOpenMarksCalculator: () -> Unit = {}
) {
    val context = LocalContext.current
    var profile by remember {
        mutableStateOf(LocalStudentProfileRepository(context).buildVerifiedLiveProfile())
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NexoraBackground)
            .statusBarsPadding()
            .testTag("ai_and_rank_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(NexoraCyan.copy(alpha = 0.15f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WorkspacePremium,
                            contentDescription = null,
                            tint = NexoraCyan,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Study Hub",
                            color = NexoraTextPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "AI Coach & Global Leaderboard",
                            color = NexoraCyan,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 90.dp)
            ) {
                // 1. AI Study Coach Banner Card
                item {
                    NexoraCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenAiChat)
                            .testTag("ai_coach_banner_card"),
                        cornerRadius = 22.dp,
                        contentPadding = 18.dp,
                        borderColor = NexoraCyan.copy(alpha = 0.5f),
                        containerColor = NexoraSurface
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .background(NexoraCyan.copy(alpha = 0.2f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.SmartToy,
                                        contentDescription = null,
                                        tint = NexoraCyan,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column {
                                    Text(
                                        text = "Nexora AI Study Coach",
                                        color = NexoraTextPrimary,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Ask Commerce doubts, exam tips & strategy",
                                        color = NexoraTextSecondary,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Button(
                                onClick = onOpenAiChat,
                                colors = ButtonDefaults.buttonColors(containerColor = NexoraCyan),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Ask AI", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // 2. Exam Countdown Widget (Gujarat Board Class 12 Exams)
                item {
                    ExamCountdownWidget(
                        onNavigateToExam = onOpenMarksCalculator,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // 3. Daily Study Tips
                item {
                    DailyStudyTipsCard()
                }

                // 4. Weekly Challenge Card
                item {
                    WeeklyChallengeCard()
                }

                // 2. My Study Rank & Points Summary Card
                item {
                    NexoraCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenLeaderboardFull)
                            .testTag("rank_summary_card"),
                        cornerRadius = 22.dp,
                        contentPadding = 18.dp,
                        borderColor = NexoraMagenta.copy(alpha = 0.4f),
                        containerColor = NexoraSurface
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = NexoraGold, modifier = Modifier.size(22.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Global Leaderboard Status",
                                        color = NexoraTextPrimary,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                TextButton(onClick = onOpenLeaderboardFull) {
                                    Text("View All", color = NexoraCyan, fontWeight = FontWeight.Bold)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Competition Points", fontSize = 11.sp, color = NexoraTextSecondary)
                                    Text("${profile.competitionPoints} pts", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = NexoraGold)
                                }
                                Column {
                                    Text("Total Study Time", fontSize = 11.sp, color = NexoraTextSecondary)
                                    Text("${profile.totalFocusedMinutes / 60}h ${profile.totalFocusedMinutes % 60}m", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = NexoraCyan)
                                }
                                Column {
                                    Text("Study Streak", fontSize = 11.sp, color = NexoraTextSecondary)
                                    Text("${profile.studyStreakDays} Days", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = NexoraSuccess)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
