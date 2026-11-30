package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.model.StudentProfile
import com.example.core.model.Subject
import com.example.core.repository.LocalStudentProfileRepository
import com.example.ui.animation.bounceClick
import com.example.ui.components.NexoraCard
import com.example.ui.components.NexoraPrimaryButton
import com.example.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditProfileScreen(
    studentProfile: StudentProfile,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val initialName = if (
        studentProfile.studentName == "Class 12 Student" ||
        studentProfile.studentName == "Student" ||
        studentProfile.studentName == "Google Student"
    ) "" else studentProfile.studentName

    var nameInput by remember { mutableStateOf(initialName) }
    var schoolInput by remember { mutableStateOf(studentProfile.schoolName) }
    var emailInput by remember { mutableStateOf(studentProfile.email) }
    var classLevelInput by remember { mutableStateOf(studentProfile.classLevel.ifBlank { "Class 12 Commerce" }) }
    var selectedMedium by remember { mutableStateOf(studentProfile.medium.ifBlank { "Gujarati Medium" }) }
    var targetMarksInput by remember { mutableStateOf(studentProfile.targetMarks.ifBlank { "90+ Marks" }) }
    var selectedTargetYear by remember { mutableStateOf(studentProfile.targetYear.ifBlank { "2027" }) }
    var careerGoalInput by remember { mutableStateOf(studentProfile.careerGoal) }
    var selectedFocusSubject by remember { mutableStateOf(studentProfile.favoriteSubject) }
    var dailyStudyHours by remember { mutableIntStateOf(studentProfile.dailyStudyGoalHours.coerceIn(1, 12)) }
    var weeklyStudyHours by remember { mutableIntStateOf(studentProfile.weeklyStudyGoalHours.coerceIn(5, 84)) }
    var mottoInput by remember { mutableStateOf(studentProfile.statusText) }
    var leaderboardOptIn by remember { mutableStateOf(studentProfile.leaderboardOptIn) }
    var isSaving by remember { mutableStateOf(false) }

    val mediumOptions = remember { listOf("Gujarati Medium", "English Medium") }
    val targetMarksPresets = remember { listOf("95%+ Topper", "90+ Marks", "85+ Marks", "80+ Marks") }
    val yearOptions = remember { listOf("2026", "2027", "2028") }
    val careerGoalPresets = remember { listOf("Chartered Accountant (CA)", "Company Secretary (CS)", "MBA", "B.Com Honors", "Entrepreneur") }
    val dailyHourPresets = remember { listOf(2, 3, 4, 5, 6) }
    val weeklyHourPresets = remember { listOf(15, 25, 35, 45) }

    BackHandler {
        onBackClick()
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = NexoraCyan,
        unfocusedBorderColor = NexoraBorder,
        focusedContainerColor = NexoraBackground,
        unfocusedContainerColor = NexoraBackground
    )

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("edit_profile_screen"),
        containerColor = NexoraBackground,
        contentWindowInsets = WindowInsets.systemBars
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            // Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier
                        .size(44.dp)
                        .background(NexoraSurfaceVariant, CircleShape)
                        .bounceClick { onBackClick() }
                        .testTag("edit_profile_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = NexoraTextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Complete Your Profile",
                        color = NexoraTextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "All details are optional — fill what you want and tap Save",
                        color = NexoraTextSecondary,
                        fontSize = 12.sp
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(top = 6.dp, bottom = 28.dp)
            ) {
                // Section 1: Basic Student Identity
                item(key = "basic_identity") {
                    NexoraCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 22.dp,
                        contentPadding = 20.dp
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            SectionHeaderRow(
                                icon = Icons.Outlined.Person,
                                title = "Basic Information",
                                badge = "Optional"
                            )

                            OutlinedTextField(
                                value = nameInput,
                                onValueChange = { nameInput = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("edit_name_input"),
                                label = { Text("Student Name") },
                                placeholder = { Text("e.g. Aarav Patel") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors
                            )

                            OutlinedTextField(
                                value = schoolInput,
                                onValueChange = { schoolInput = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("edit_school_input"),
                                label = { Text("School / Institute Name") },
                                placeholder = { Text("e.g. St. Xavier's High School") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors
                            )

                            OutlinedTextField(
                                value = classLevelInput,
                                onValueChange = { classLevelInput = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("edit_class_input"),
                                label = { Text("Class & Stream") },
                                placeholder = { Text("Class 12 Commerce") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors
                            )

                            OutlinedTextField(
                                value = emailInput,
                                onValueChange = { emailInput = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("edit_email_input"),
                                label = { Text("Email Address") },
                                placeholder = { Text("e.g. student@email.com") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Study Medium",
                                    color = NexoraTextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    mediumOptions.forEach { medium ->
                                        val selected = selectedMedium == medium
                                        FilterChip(
                                            selected = selected,
                                            onClick = { selectedMedium = medium },
                                            label = { Text(medium, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = NexoraCyan.copy(alpha = 0.16f),
                                                selectedLabelColor = NexoraCyan
                                            ),
                                            border = BorderStroke(1.dp, if (selected) NexoraCyan else NexoraBorder),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Section 2: Target Goal, Board Year & Career Ambition
                item(key = "academic_goal") {
                    NexoraCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 22.dp,
                        contentPadding = 20.dp
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            SectionHeaderRow(
                                icon = Icons.Outlined.EmojiEvents,
                                title = "Your Goal & Ambition",
                                badge = "Optional"
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Target Board Marks",
                                    color = NexoraTextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    targetMarksPresets.forEach { preset ->
                                        val selected = targetMarksInput == preset
                                        FilterChip(
                                            selected = selected,
                                            onClick = { targetMarksInput = preset },
                                            label = { Text(preset, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = NexoraGold.copy(alpha = 0.18f),
                                                selectedLabelColor = Color(0xFFB45309)
                                            ),
                                            border = BorderStroke(1.dp, if (selected) NexoraGold else NexoraBorder),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = targetMarksInput,
                                onValueChange = { targetMarksInput = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("edit_target_marks_input"),
                                label = { Text("Custom Target Goal / Marks") },
                                placeholder = { Text("e.g. 95% in Class 12 Boards") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Board Exam Year",
                                    color = NexoraTextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    yearOptions.forEach { year ->
                                        val selected = selectedTargetYear == year
                                        FilterChip(
                                            selected = selected,
                                            onClick = { selectedTargetYear = year },
                                            label = { Text(year, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = NexoraCyan.copy(alpha = 0.16f),
                                                selectedLabelColor = NexoraCyan
                                            ),
                                            border = BorderStroke(1.dp, if (selected) NexoraCyan else NexoraBorder),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Dream Career / Future Goal",
                                    color = NexoraTextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    careerGoalPresets.forEach { preset ->
                                        val selected = careerGoalInput == preset
                                        FilterChip(
                                            selected = selected,
                                            onClick = {
                                                careerGoalInput = if (selected) "" else preset
                                            },
                                            label = { Text(preset, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = NexoraPurple.copy(alpha = 0.16f),
                                                selectedLabelColor = NexoraPurple
                                            ),
                                            border = BorderStroke(1.dp, if (selected) NexoraPurple else NexoraBorder),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = careerGoalInput,
                                onValueChange = { careerGoalInput = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("edit_career_goal_input"),
                                label = { Text("Career Goal / Dream Profession") },
                                placeholder = { Text("e.g. Chartered Accountant (CA)") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Favorite / Priority Subject",
                                    color = NexoraTextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Subject.OFFICIAL_SUBJECTS.forEach { subject ->
                                        val selected = selectedFocusSubject == subject.name
                                        FilterChip(
                                            selected = selected,
                                            onClick = {
                                                selectedFocusSubject = if (selected) "" else subject.name
                                            },
                                            label = { Text(subject.name, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = NexoraCyan.copy(alpha = 0.16f),
                                                selectedLabelColor = NexoraCyan
                                            ),
                                            border = BorderStroke(1.dp, if (selected) NexoraCyan else NexoraBorder),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Section 3: Study Routine & Personal Motto
                item(key = "study_routine") {
                    NexoraCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 22.dp,
                        contentPadding = 20.dp
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            SectionHeaderRow(
                                icon = Icons.Outlined.Schedule,
                                title = "Study Routine & Motto",
                                badge = "Optional"
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Daily Study Target: $dailyStudyHours hrs / day",
                                    color = NexoraTextPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    dailyHourPresets.forEach { hrs ->
                                        val selected = dailyStudyHours == hrs
                                        FilterChip(
                                            selected = selected,
                                            onClick = { dailyStudyHours = hrs },
                                            label = { Text("${hrs}h", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = NexoraCyan.copy(alpha = 0.16f),
                                                selectedLabelColor = NexoraCyan
                                            ),
                                            border = BorderStroke(1.dp, if (selected) NexoraCyan else NexoraBorder),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Weekly Study Goal: $weeklyStudyHours hrs / week",
                                    color = NexoraTextPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    weeklyHourPresets.forEach { hrs ->
                                        val selected = weeklyStudyHours == hrs
                                        FilterChip(
                                            selected = selected,
                                            onClick = { weeklyStudyHours = hrs },
                                            label = { Text("${hrs}h", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = NexoraElectricBlue.copy(alpha = 0.16f),
                                                selectedLabelColor = NexoraElectricBlue
                                            ),
                                            border = BorderStroke(1.dp, if (selected) NexoraElectricBlue else NexoraBorder),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = mottoInput,
                                onValueChange = { mottoInput = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("edit_motto_input"),
                                label = { Text("Personal Study Motto / Bio") },
                                placeholder = { Text("e.g. Small daily progress leads to big results!") },
                                maxLines = 2,
                                shape = RoundedCornerShape(14.dp),
                                colors = fieldColors
                            )
                        }
                    }
                }

                // Section 4: Privacy Settings
                item(key = "privacy_settings") {
                    NexoraCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 22.dp,
                        contentPadding = 20.dp
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SectionHeaderRow(
                                icon = Icons.Outlined.Visibility,
                                title = "Privacy & Visibility",
                                badge = null
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Show on Global Leaderboard",
                                        color = NexoraTextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "Allow other students to view your rank and study points.",
                                        color = NexoraTextSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Switch(
                                    checked = leaderboardOptIn,
                                    onCheckedChange = { leaderboardOptIn = it },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = NexoraCyan,
                                        checkedTrackColor = NexoraCyan.copy(alpha = 0.4f)
                                    )
                                )
                            }
                        }
                    }
                }

                // Section 5: Always-available Save Button at the bottom (no mandatory fields!)
                item(key = "save_section") {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Don't want to fill everything right now? You can tap Save anytime and update later.",
                            color = NexoraTextSecondary,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp
                        )
                        NexoraPrimaryButton(
                            text = if (isSaving) "Saving Profile..." else "Save",
                            onClick = {
                                isSaving = true
                                scope.launch {
                                    try {
                                        val finalName = nameInput.trim().ifBlank {
                                            studentProfile.studentName.ifBlank { "Class 12 Student" }
                                        }
                                        val updated = studentProfile.copy(
                                            studentName = finalName,
                                            schoolName = schoolInput.trim(),
                                            email = emailInput.trim(),
                                            classLevel = classLevelInput.trim().ifBlank { "Class 12 Commerce" },
                                            medium = selectedMedium,
                                            targetMarks = targetMarksInput.trim().ifBlank { "90+ Marks" },
                                            targetYear = selectedTargetYear,
                                            careerGoal = careerGoalInput.trim(),
                                            favoriteSubject = selectedFocusSubject,
                                            dailyStudyGoalHours = dailyStudyHours,
                                            weeklyStudyGoalHours = weeklyStudyHours,
                                            statusText = mottoInput.trim(),
                                            leaderboardOptIn = leaderboardOptIn,
                                            updatedAt = System.currentTimeMillis()
                                        )
                                        val repo = LocalStudentProfileRepository(context)
                                        repo.saveProfile(updated)
                                        Toast.makeText(context, "Profile saved successfully!", Toast.LENGTH_SHORT).show()
                                        onBackClick()
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "Failed to save: ${e.message}", Toast.LENGTH_SHORT).show()
                                    } finally {
                                        isSaving = false
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_profile_button"),
                            enabled = !isSaving
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeaderRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    badge: String?
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = NexoraCyan,
                modifier = Modifier.size(21.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = title,
                color = NexoraTextPrimary,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
        if (badge != null) {
            Surface(
                color = NexoraSurfaceVariant,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, NexoraBorder)
            ) {
                Text(
                    text = badge,
                    color = NexoraTextSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}
