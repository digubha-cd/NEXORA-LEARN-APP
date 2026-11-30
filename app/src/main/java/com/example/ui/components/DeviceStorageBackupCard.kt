package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.repository.StudyPlannerRepository
import com.example.core.storage.StudentDeviceStorageManager
import com.example.core.storage.StudentPreferences
import com.example.ui.theme.*
import kotlinx.coroutines.launch

/**
 * Full Phone Storage Backup & Completed-Item Retention settings section.
 * Uses Android Storage Access Framework (OpenDocumentTree / OpenDocument) to ask
 * explicit student folder permission without requiring broad storage permissions.
 */
@Composable
fun DeviceStorageBackupSettingsCard(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val status by StudentDeviceStorageManager.status.collectAsStateWithLifecycle()
    val autoClearNextDay by StudentPreferences.autoClearCompletedNextDayFlow.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        StudentDeviceStorageManager.refreshStatus(context)
        StudentPreferences.isAutoClearCompletedNextDay(context)
    }

    var localFeedback by remember { mutableStateOf<String?>(null) }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            scope.launch {
                val result = StudentDeviceStorageManager.onFolderPermissionGranted(context, treeUri)
                localFeedback = result.getOrElse { it.localizedMessage ?: "Permission failed" }
            }
        }
    }

    val restoreFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { fileUri ->
        if (fileUri != null) {
            scope.launch {
                val result = StudentDeviceStorageManager.restoreFromDocumentUri(context, fileUri)
                localFeedback = result.getOrElse { it.localizedMessage ?: "Restore failed" }
            }
        }
    }

    NexoraCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("device_storage_settings_card"),
        cornerRadius = 28.dp,
        contentPadding = 20.dp,
        borderColor = if (status.hasFolderPermission) NexoraSuccess.copy(alpha = 0.35f) else NexoraCyan.copy(alpha = 0.35f)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // Section Title
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .background(NexoraSuccess.copy(alpha = 0.14f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SdStorage,
                        contentDescription = stringResource(R.string.storage_section_title),
                        tint = NexoraSuccess,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.storage_section_title),
                        color = NexoraTextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Never auto-deletes data • App MB may grow safely",
                        color = NexoraTextSecondary,
                        fontSize = 11.5.sp
                    )
                }
            }

            // Status Pill (Unified Permanent Local Storage + Phone Folder Backup)
            val statusColor = when {
                status.hasFolderPermission -> NexoraSuccess
                status.hasPermanentStorageConsent -> NexoraCyan
                else -> NexoraWarning
            }
            Surface(
                color = statusColor.copy(alpha = 0.12f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (status.hasFolderPermission || status.hasPermanentStorageConsent) {
                            Icons.Filled.CheckCircle
                        } else {
                            Icons.Outlined.FolderOff
                        },
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (status.hasFolderPermission) {
                                stringResource(R.string.storage_status_connected)
                            } else if (status.hasPermanentStorageConsent) {
                                stringResource(R.string.storage_consent_badge_active)
                            } else {
                                stringResource(R.string.storage_status_not_connected)
                            },
                            color = NexoraTextPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (status.hasFolderPermission) {
                                "Folder: ${status.folderLabel} • Last saved: ${status.formattedLastBackup}"
                            } else {
                                "All edits, tasks, chapters & sessions stay saved forever in app storage (app MB may grow). Tap below to allow unlimited storage & select a phone folder together."
                            },
                            color = NexoraTextSecondary,
                            fontSize = 11.sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.storage_local_size_label, status.formattedLocalStorageSize),
                            color = statusColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Unified Grant Permission Button (Approves unlimited app MB growth + opens Phone Folder picker together)
            Button(
                onClick = {
                    StudentDeviceStorageManager.grantPermanentStorageConsent(context)
                    folderPickerLauncher.launch(null)
                },
                enabled = !status.isBusy,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (status.hasFolderPermission) NexoraElectricBlue else NexoraSuccess,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("grant_phone_folder_permission_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.FolderOpen,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (status.hasFolderPermission) {
                        stringResource(R.string.storage_change_folder_btn)
                    } else {
                        stringResource(R.string.storage_grant_permission_btn)
                    },
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Auto-Backup Switch
            if (status.hasFolderPermission) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(NexoraSurfaceVariant.copy(alpha = 0.55f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = stringResource(R.string.storage_auto_backup_title),
                            color = NexoraTextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.storage_auto_backup_subtitle),
                            color = NexoraTextSecondary,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }
                    Switch(
                        checked = status.autoBackupEnabled,
                        onCheckedChange = { enabled ->
                            StudentDeviceStorageManager.setAutoBackupEnabled(context, enabled)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = NexoraSuccess
                        ),
                        modifier = Modifier.testTag("phone_auto_backup_switch")
                    )
                }
            }

            // Save Now & Restore Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val result = StudentDeviceStorageManager.saveBackupNow(context)
                            localFeedback = result.getOrElse { it.localizedMessage ?: "Save failed" }
                        }
                    },
                    enabled = !status.isBusy,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NexoraCyan.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NexoraCyan),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("save_backup_now_button")
                ) {
                    if (status.isBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.storage_save_now_btn), fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }

                OutlinedButton(
                    onClick = { restoreFileLauncher.launch(arrayOf("application/json", "*/*")) },
                    enabled = !status.isBusy,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NexoraPurple.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NexoraPurple),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("restore_backup_file_button")
                ) {
                    Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.storage_restore_btn), fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Status feedback message
            val feedbackText = localFeedback ?: status.lastStatusMessage
            AnimatedVisibility(visible = !feedbackText.isNullOrBlank()) {
                Surface(
                    color = NexoraCyan.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = feedbackText.orEmpty(),
                        color = NexoraCyan,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            HorizontalDivider(color = NexoraBorder.copy(alpha = 0.35f))

            // Ticked / Completed Tasks Retention Option
            Text(
                text = stringResource(R.string.storage_ticked_items_header),
                color = NexoraTextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold
            )

            RetentionOptionTile(
                title = stringResource(R.string.storage_keep_forever_title),
                subtitle = stringResource(R.string.storage_keep_forever_subtitle),
                selected = !autoClearNextDay,
                accentColor = NexoraSuccess,
                onClick = {
                    StudentPreferences.setAutoClearCompletedNextDay(context, false)
                    localFeedback = "Ticked tasks & chapters will now stay saved permanently."
                },
                modifier = Modifier.testTag("retention_keep_forever_option")
            )

            RetentionOptionTile(
                title = stringResource(R.string.storage_auto_clear_title),
                subtitle = stringResource(R.string.storage_auto_clear_subtitle),
                selected = autoClearNextDay,
                accentColor = NexoraWarning,
                onClick = {
                    StudentPreferences.setAutoClearCompletedNextDay(context, true)
                    val cleared = StudyPlannerRepository.applyCompletedTaskRetentionIfEnabled(context)
                    localFeedback = if (cleared > 0) {
                        "Auto-clear enabled ($cleared old completed task${if (cleared == 1) "" else "s"} cleaned)."
                    } else {
                        "Auto-clear enabled: completed tasks from past days will clear the next day."
                    }
                },
                modifier = Modifier.testTag("retention_auto_clear_next_day_option")
            )
        }
    }
}

@Composable
private fun RetentionOptionTile(
    title: String,
    subtitle: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) accentColor.copy(alpha = 0.1f) else NexoraSurfaceVariant.copy(alpha = 0.55f))
            .border(
                width = 1.dp,
                color = if (selected) accentColor else NexoraBorder.copy(alpha = 0.35f),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = title,
                color = if (selected) accentColor else NexoraTextPrimary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = NexoraTextSecondary,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
        }
        if (selected) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = "Selected",
                tint = accentColor,
                modifier = Modifier.size(22.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .border(1.5.dp, NexoraBorder, CircleShape)
            )
        }
    }
}

/**
 * Compact one-tap prompt banner shown on HomeScreen until the student grants phone folder backup permission
 * or taps Later.
 */
@Composable
fun PhoneStoragePermissionPromptBanner(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val status by StudentDeviceStorageManager.status.collectAsStateWithLifecycle()
    var dismissed by remember { mutableStateOf(StudentPreferences.isStoragePromptDismissed(context)) }
    var feedback by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        StudentDeviceStorageManager.refreshStatus(context)
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            scope.launch {
                val result = StudentDeviceStorageManager.onFolderPermissionGranted(context, treeUri)
                feedback = result.getOrElse { it.localizedMessage }
                if (result.isSuccess) {
                    dismissed = true
                }
            }
        }
    }

    AnimatedVisibility(visible = !status.hasFolderPermission && !dismissed) {
        NexoraCard(
            modifier = modifier
                .fillMaxWidth()
                .testTag("home_phone_storage_banner"),
            cornerRadius = 22.dp,
            contentPadding = 16.dp,
            borderColor = NexoraSuccess.copy(alpha = 0.4f)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(NexoraSuccess.copy(alpha = 0.14f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SdStorage,
                            contentDescription = null,
                            tint = NexoraSuccess,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.storage_home_banner_title),
                            color = NexoraTextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = stringResource(R.string.storage_home_banner_subtitle),
                            color = NexoraTextSecondary,
                            fontSize = 11.5.sp,
                            lineHeight = 15.sp
                        )
                    }
                }

                if (!feedback.isNullOrBlank()) {
                    Text(
                        text = feedback!!,
                        color = NexoraWarning,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            StudentDeviceStorageManager.grantPermanentStorageConsent(context)
                            folderPickerLauncher.launch(null)
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NexoraSuccess,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("home_allow_phone_storage_button")
                    ) {
                        Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.storage_home_banner_allow),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    TextButton(
                        onClick = {
                            dismissed = true
                            StudentPreferences.setStoragePromptDismissed(context, true)
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("home_later_phone_storage_button")
                    ) {
                        Text(
                            text = stringResource(R.string.storage_home_banner_later),
                            color = NexoraTextSecondary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
