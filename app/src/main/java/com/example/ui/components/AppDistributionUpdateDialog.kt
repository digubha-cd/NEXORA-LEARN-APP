package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.R
import com.example.core.update.AppDistributionReleaseInfo
import com.example.core.update.AppDistributionState
import com.example.core.update.GitHubUpdateManager
import com.example.ui.theme.*

/**
 * Material 3 In-App Update dialog powered by Firebase App Distribution.
 * Displays release notes, version jump, live download progress bar, and direct install button.
 */
@Composable
fun AppDistributionUpdateDialog(
    releaseInfo: AppDistributionReleaseInfo,
    updateState: AppDistributionState,
    onInstallNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val isDownloading = updateState is AppDistributionState.Downloading
    val isInstalling = updateState is AppDistributionState.Installing

    Dialog(
        onDismissRequest = {
            if (!isDownloading && !isInstalling) onDismiss()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = !isDownloading && !isInstalling,
            dismissOnClickOutside = !isDownloading && !isInstalling
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 460.dp)
                .testTag("app_distribution_update_dialog"),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, NexoraCyan.copy(alpha = 0.3f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(NexoraCyan.copy(alpha = 0.16f), NexoraPurple.copy(alpha = 0.22f))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SystemUpdate,
                        contentDescription = stringResource(R.string.app_dist_dialog_title),
                        tint = NexoraCyan,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = stringResource(R.string.app_dist_dialog_title),
                    color = NexoraTextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = stringResource(R.string.app_dist_dialog_subtitle),
                    color = NexoraTextSecondary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Version transition pill
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NexoraCyan.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, NexoraCyan.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "v${BuildConfig.VERSION_NAME}",
                            color = NexoraTextSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = NexoraCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "v${releaseInfo.displayVersion} (#${releaseInfo.versionCode})",
                            color = NexoraCyan,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Release notes box
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp, max = 160.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = NexoraSurfaceVariant,
                    border = BorderStroke(1.dp, NexoraBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.update_whats_new_label),
                            color = NexoraCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = releaseInfo.releaseNotes,
                            color = NexoraTextPrimary,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                    }
                }

                // Live Download Progress Section
                if (updateState is AppDistributionState.Downloading) {
                    Spacer(modifier = Modifier.height(16.dp))
                    val downloadedLabel = GitHubUpdateManager.formatFileSize(updateState.bytesDownloaded)
                    val totalLabel = GitHubUpdateManager.formatFileSize(updateState.totalBytes)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (downloadedLabel != null && totalLabel != null) {
                                "Downloading $downloadedLabel / $totalLabel"
                            } else {
                                "Downloading update..."
                            },
                            color = NexoraTextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${updateState.progressPercent}%",
                            color = NexoraCyan,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { updateState.progressPercent / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = NexoraCyan,
                        trackColor = NexoraSurfaceVariant
                    )
                } else if (isInstalling) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = NexoraCyan
                        )
                        Text(
                            text = "Preparing Android installer...",
                            color = NexoraTextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Install Now Button
                Button(
                    onClick = onInstallNow,
                    enabled = !isDownloading && !isInstalling,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("app_dist_install_now_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NexoraCyan)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Download,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isDownloading) {
                            "Downloading (${(updateState as AppDistributionState.Downloading).progressPercent}%)..."
                        } else {
                            stringResource(R.string.update_install_now_btn)
                        },
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                if (!isDownloading && !isInstalling) {
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("app_dist_later_button")
                    ) {
                        Text(
                            text = stringResource(R.string.update_later_btn),
                            color = NexoraTextSecondary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
