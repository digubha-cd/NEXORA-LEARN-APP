package com.example.ui.components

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
import com.example.BuildConfig
import com.example.R
import com.example.core.config.NexoraRemoteConfigManager
import com.example.core.config.RemoteConfigSyncState
import com.example.core.update.AppDistributionState
import com.example.core.update.AppDistributionUpdateManager
import com.example.ui.theme.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Settings card for Firebase App Distribution In-App Updates.
 * Allows testers/users to sign in once, check for new releases, see download progress,
 * and install updates directly inside the app.
 */
@Composable
fun FirebaseAppDistributionCard(
    modifier: Modifier = Modifier
) {
    val isTesterSignedIn by AppDistributionUpdateManager.isTesterSignedIn.collectAsStateWithLifecycle()
    val distState by AppDistributionUpdateManager.state.collectAsStateWithLifecycle()
    val isFullSdk = remember { AppDistributionUpdateManager.isFullSdkAvailable() }

    LaunchedEffect(Unit) {
        AppDistributionUpdateManager.refreshTesterSignInStatus()
    }

    NexoraCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("firebase_app_distribution_card"),
        cornerRadius = 28.dp,
        contentPadding = 20.dp
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .background(NexoraPurple.copy(alpha = 0.14f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SystemUpdateAlt,
                        contentDescription = null,
                        tint = NexoraPurple,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_dist_settings_title),
                        color = NexoraTextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) • Direct In-App Install",
                        color = NexoraTextSecondary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Text(
                text = stringResource(R.string.app_dist_settings_subtitle),
                color = NexoraTextSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )

            // Tester Sign-In Status Pill
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = if (isTesterSignedIn) Color(0xFFECFDF5) else NexoraSurfaceVariant,
                border = BorderStroke(
                    1.dp,
                    if (isTesterSignedIn) Color(0xFFA7F3D0) else NexoraBorder
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (isTesterSignedIn) Icons.Outlined.VerifiedUser else Icons.Outlined.PersonOutline,
                            contentDescription = null,
                            tint = if (isTesterSignedIn) Color(0xFF059669) else NexoraTextSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when {
                                !isFullSdk -> "Play Store Release Build (In-app beta updater disabled)"
                                isTesterSignedIn -> "Tester Account Connected (Auto-alerts active)"
                                else -> "Sign in as tester to receive instant in-app updates"
                            },
                            color = if (isTesterSignedIn) Color(0xFF065F46) else NexoraTextPrimary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Live State Feedback
            when (val state = distState) {
                is AppDistributionState.Downloading -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Downloading update inside app...",
                                color = NexoraTextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${state.progressPercent}%",
                                color = NexoraPurple,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        LinearProgressIndicator(
                            progress = { state.progressPercent / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = NexoraPurple,
                            trackColor = NexoraSurfaceVariant
                        )
                    }
                }
                is AppDistributionState.UpdateAvailable -> {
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
                            Text(
                                text = "New release v${state.release.displayVersion} (Build ${state.release.versionCode}) ready!",
                                color = NexoraTextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Button(
                                onClick = { AppDistributionUpdateManager.installAvailableUpdate() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("settings_app_dist_install_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NexoraSuccess)
                            ) {
                                Icon(Icons.Outlined.Download, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.update_install_now_btn), color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                is AppDistributionState.UpToDate -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFECFDF5)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = Color(0xFF059669), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "App is up to date on Firebase App Distribution.",
                                color = Color(0xFF065F46),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
                is AppDistributionState.Error -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFFFF1F2)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = Color(0xFFE11D48), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = state.message, color = Color(0xFF9F1239), fontSize = 11.5.sp)
                        }
                    }
                }
                else -> Unit
            }

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (isTesterSignedIn) {
                            AppDistributionUpdateManager.signOutTester()
                        } else {
                            AppDistributionUpdateManager.signInTester(checkAfterSignIn = true)
                        }
                    },
                    enabled = isFullSdk && distState !is AppDistributionState.SigningIn && distState !is AppDistributionState.Downloading,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("app_dist_tester_auth_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NexoraPurple.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = if (isTesterSignedIn) "Sign Out" else "Tester Sign-In",
                        color = NexoraPurple,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Button(
                    onClick = { AppDistributionUpdateManager.updateIfNewReleaseAvailable() },
                    enabled = isFullSdk && distState !is AppDistributionState.Checking && distState !is AppDistributionState.Downloading,
                    modifier = Modifier
                        .weight(1.35f)
                        .height(48.dp)
                        .testTag("app_dist_check_update_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NexoraPurple)
                ) {
                    if (distState is AppDistributionState.Checking || distState is AppDistributionState.SigningIn) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Checking...", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Outlined.SystemUpdate, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.app_dist_check_now_btn),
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

/**
 * Settings card displaying live Firebase Remote Config status, active feature flags,
 * dynamic AI model parameter, and a manual Refresh button.
 */
@Composable
fun RemoteConfigSettingsCard(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val config by NexoraRemoteConfigManager.configState.collectAsStateWithLifecycle()
    val syncState by NexoraRemoteConfigManager.syncState.collectAsStateWithLifecycle()

    NexoraCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("remote_config_settings_card"),
        cornerRadius = 28.dp,
        contentPadding = 20.dp
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .background(NexoraGold.copy(alpha = 0.16f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = null,
                        tint = NexoraGold,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.remote_config_title),
                        color = NexoraTextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = stringResource(R.string.remote_config_subtitle),
                        color = NexoraTextSecondary,
                        fontSize = 11.5.sp
                    )
                }
            }

            // Active Dynamic Parameters Summary
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = NexoraSurfaceVariant,
                border = BorderStroke(1.dp, NexoraBorder)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RemoteFlagRow("Gemini Primary Model", config.geminiPrimaryModel)
                    RemoteFlagRow("Gemini Backup Model", config.geminiFallbackModel)
                    RemoteFlagRow("AI Chat Feature", if (config.featureAiChatEnabled) "ON" else "OFF")
                    RemoteFlagRow("Daily Study Tips", if (config.featureDailyTipsEnabled) "ON" else "OFF")
                    RemoteFlagRow("Weekly Study Chart", if (config.featureWeeklyChartEnabled) "ON" else "OFF")
                    RemoteFlagRow("Live Announcement", if (config.hasActiveAnnouncement) "ACTIVE" else "OFF")
                }
            }

            // Sync Status Feedback
            when (val state = syncState) {
                is RemoteConfigSyncState.Synced -> {
                    val timeStr = remember(state.syncedAtMillis) {
                        SimpleDateFormat("h:mm:ss a", Locale.getDefault()).format(Date(state.syncedAtMillis))
                    }
                    Text(
                        text = if (state.activatedNewValues) {
                            "Synced live parameters at $timeStr (updated)"
                        } else {
                            "Synced with Firebase Remote Config at $timeStr"
                        },
                        color = NexoraSuccess,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                is RemoteConfigSyncState.Error -> {
                    Text(
                        text = "Using cached defaults (${state.message})",
                        color = NexoraTextSecondary,
                        fontSize = 11.5.sp
                    )
                }
                else -> Unit
            }

            Button(
                onClick = {
                    coroutineScope.launch {
                        NexoraRemoteConfigManager.fetchAndActivateNow(context)
                    }
                },
                enabled = syncState !is RemoteConfigSyncState.Fetching,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("refresh_remote_config_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NexoraCyan)
            ) {
                if (syncState is RemoteConfigSyncState.Fetching) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Fetching Live Config...", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Outlined.CloudSync, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.remote_config_fetch_btn),
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun RemoteFlagRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = NexoraTextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = value,
            color = NexoraTextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
