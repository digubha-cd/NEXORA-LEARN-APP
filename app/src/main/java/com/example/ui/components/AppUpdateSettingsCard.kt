package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.update.GitHubUpdateManager
import com.example.core.update.UpdateCheckState
import com.example.ui.theme.*
import kotlinx.coroutines.launch

/**
 * Settings card for configuring GitHub Release automatic app updates.
 * Users enter their GitHub `username/repo` once, toggle automatic check on app open,
 * and can check or trigger "Install Now" anytime.
 */
@Composable
fun AppUpdateSettingsCard(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val updateState by GitHubUpdateManager.updateState.collectAsStateWithLifecycle()

    var repoInput by remember { mutableStateOf(GitHubUpdateManager.getConfiguredRepo(context)) }
    var autoCheckEnabled by remember { mutableStateOf(GitHubUpdateManager.isAutoCheckEnabled(context)) }
    val currentVersion = remember { GitHubUpdateManager.getCurrentVersionName() }
    val currentBuild = remember { GitHubUpdateManager.getCurrentVersionCode() }
    val currentApkSizeMb = remember(context) { GitHubUpdateManager.getInstalledApkSizeFormatted(context) }

    NexoraCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("app_update_settings_card"),
        cornerRadius = 28.dp,
        contentPadding = 20.dp
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // Section Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(NexoraCyan.copy(alpha = 0.12f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SystemUpdate,
                            contentDescription = null,
                            tint = NexoraCyan,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.update_settings_title),
                            color = NexoraTextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Installed: v$currentVersion (Build $currentBuild) • $currentApkSizeMb",
                            color = NexoraTextSecondary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.update_settings_subtitle),
                color = NexoraTextSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )

            // GitHub Repository Slug Field
            OutlinedTextField(
                value = repoInput,
                onValueChange = { repoInput = it },
                label = { Text(stringResource(R.string.update_repo_label), fontSize = 12.sp) },
                placeholder = { Text("username/repo-name", fontSize = 13.sp) },
                singleLine = true,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Code,
                        contentDescription = null,
                        tint = NexoraCyan,
                        modifier = Modifier.size(18.dp)
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("github_repo_input"),
                shape = RoundedCornerShape(14.dp)
            )

            // Auto-check toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = stringResource(R.string.update_auto_check_title),
                        color = NexoraTextPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(R.string.update_auto_check_subtitle),
                        color = NexoraTextSecondary,
                        fontSize = 11.sp
                    )
                }
                Switch(
                    checked = autoCheckEnabled,
                    onCheckedChange = { enabled ->
                        autoCheckEnabled = enabled
                        GitHubUpdateManager.setAutoCheckEnabled(context, enabled)
                    },
                    modifier = Modifier.testTag("auto_check_update_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = NexoraCyan,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = NexoraBorder
                    )
                )
            }

            // Status Banner
            when (val state = updateState) {
                is UpdateCheckState.UpdateAvailable -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = NexoraSuccess.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, NexoraSuccess.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.NewReleases,
                                    contentDescription = null,
                                    tint = NexoraSuccess,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                val remoteSizeLabel = GitHubUpdateManager.formatFileSize(state.updateInfo.apkSizeBytes)
                                val sizeSuffix = if (remoteSizeLabel != null) " ($remoteSizeLabel)" else ""
                                Text(
                                    text = "New update v${state.updateInfo.latestVersion}$sizeSuffix is available!",
                                    color = NexoraTextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Button(
                                onClick = {
                                    GitHubUpdateManager.openUpdateDownload(context, state.updateInfo)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("settings_install_now_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NexoraSuccess)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Download,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.update_install_now_btn),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                is UpdateCheckState.UpToDate -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFECFDF5)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF059669),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "You're on the latest version (v${state.currentVersion}).",
                                color = Color(0xFF065F46),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
                is UpdateCheckState.Error -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFFFF1F2)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ErrorOutline,
                                contentDescription = null,
                                tint = Color(0xFFE11D48),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = state.message,
                                color = Color(0xFF9F1239),
                                fontSize = 11.5.sp
                            )
                        }
                    }
                }
                is UpdateCheckState.NotConfigured -> {
                    Text(
                        text = stringResource(R.string.update_repo_hint),
                        color = NexoraTextMuted,
                        fontSize = 11.5.sp
                    )
                }
                else -> Unit
            }

            // Action Buttons: Save Repo & Check for Updates Now
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val normalized = GitHubUpdateManager.saveConfiguredRepo(context, repoInput)
                        repoInput = normalized
                        val msg = if (normalized.isNotBlank()) {
                            "Saved GitHub repo: $normalized"
                        } else {
                            "Please enter a valid owner/repo (e.g. user/nexora-learn)"
                        }
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("save_github_repo_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NexoraCyan.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = stringResource(R.string.update_save_repo_btn),
                        color = NexoraCyan,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Button(
                    onClick = {
                        val normalized = GitHubUpdateManager.saveConfiguredRepo(context, repoInput)
                        if (normalized.isBlank()) {
                            Toast.makeText(
                                context,
                                "Enter your GitHub username/repo first",
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            repoInput = normalized
                            coroutineScope.launch {
                                GitHubUpdateManager.checkForUpdate(context, force = true)
                            }
                        }
                    },
                    enabled = updateState !is UpdateCheckState.Checking,
                    modifier = Modifier
                        .weight(1.3f)
                        .height(48.dp)
                        .testTag("check_updates_now_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NexoraCyan)
                ) {
                    if (updateState is UpdateCheckState.Checking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Checking...", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.update_check_now_btn),
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
