@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.pichipie.pichinote.ui.screen.settings

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pichipie.pichinote.ui.components.LocalAvatarImage
import com.pichipie.pichinote.data.preferences.AppPreferences

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onSecurityClick: () -> Unit,
    onStorageClick: () -> Unit,
    onBackupClick: () -> Unit,
    onProfileClick: () -> Unit = {}
) {
    val audioQuality      by viewModel.audioQuality.collectAsStateWithLifecycle()
    val playbackSpeed     by viewModel.playbackSpeed.collectAsStateWithLifecycle()
    val showWaveform      by viewModel.showWaveform.collectAsStateWithLifecycle()
    val noiseSuppression  by viewModel.noiseSuppression.collectAsStateWithLifecycle()
    val agcEnabled        by viewModel.agcEnabled.collectAsStateWithLifecycle()
    val echoCancelEnabled by viewModel.echoCancelEnabled.collectAsStateWithLifecycle()
    val userName          by viewModel.userName.collectAsStateWithLifecycle()
    val avatarPath        by viewModel.userAvatarPath.collectAsStateWithLifecycle()

    val initials = userName.trim().split(" ")
        .mapNotNull { it.firstOrNull()?.uppercaseChar()?.toString() }
        .take(2).joinToString("")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.Bold) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {

            // ── Profile card ──────────────────────────────────────────────────
            Surface(
                onClick = onProfileClick,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(20.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Avatar
                    LocalAvatarImage(
                        avatarPath = avatarPath,
                        initials = initials.ifBlank { "?" },
                        size = 56.dp,
                        fontSize = 20.sp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            userName.ifBlank { "Set up your profile" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "Tap to edit name & photo",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Spacer(Modifier.height(8.dp))

            // ── Recording ─────────────────────────────────────────────────────
            SettingsSectionHeader("🎙  Recording")

            val qualityLabels = mapOf(
                "ECONOMY"      to "Economy — small files",
                "STANDARD"     to "Standard (recommended)",
                "MP3_QUALITY"  to "MP3-Quality AAC",
                "HIGH_QUALITY" to "High Quality",
                "LOSSLESS"     to "Lossless PCM"
            )
            var showQualityMenu by remember { mutableStateOf(false) }
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                SettingsRow(
                    title = "Audio Quality",
                    subtitle = qualityLabels[audioQuality] ?: audioQuality,
                    onClick = { showQualityMenu = true },
                    icon = Icons.Default.Mic
                )
                DropdownMenu(expanded = showQualityMenu, onDismissRequest = { showQualityMenu = false }) {
                    qualityLabels.forEach { (key, label) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = { viewModel.setAudioQuality(key); showQualityMenu = false },
                            trailingIcon = {
                                if (audioQuality == key) Icon(Icons.Default.Check, null, Modifier.size(16.dp))
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SettingsSwitchRow(
                    title = "Noise Suppression",
                    subtitle = "Reduce background noise during recording",
                    checked = noiseSuppression,
                    onCheckedChange = viewModel::setNoiseSuppression,
                    icon = Icons.Default.VolumeOff
                )
                SettingsSwitchRow(
                    title = "Auto Gain Control",
                    subtitle = "Normalize volume for quiet or loud speakers",
                    checked = agcEnabled,
                    onCheckedChange = viewModel::setAgcEnabled,
                    icon = Icons.Default.Tune
                )
                SettingsSwitchRow(
                    title = "Echo Cancellation",
                    subtitle = "Remove speaker echo during recording",
                    checked = echoCancelEnabled,
                    onCheckedChange = viewModel::setEchoCancelEnabled,
                    icon = Icons.Default.RecordVoiceOver
                )
                SettingsSwitchRow(
                    title = "Live Waveform",
                    subtitle = "Show waveform visualizer while recording",
                    checked = showWaveform,
                    onCheckedChange = viewModel::setShowWaveform,
                    icon = Icons.Default.Equalizer
                )
            }

            Spacer(Modifier.height(12.dp))

            // ── Playback ──────────────────────────────────────────────────────
            SettingsSectionHeader("▶  Playback")

            val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
            var showSpeedMenu by remember { mutableStateOf(false) }
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                SettingsRow(
                    title = "Default Playback Speed",
                    subtitle = "${playbackSpeed}×",
                    onClick = { showSpeedMenu = true },
                    icon = Icons.Default.Speed
                )
                DropdownMenu(expanded = showSpeedMenu, onDismissRequest = { showSpeedMenu = false }) {
                    speeds.forEach { s ->
                        DropdownMenuItem(
                            text = { Text("${s}×") },
                            onClick = { viewModel.setPlaybackSpeed(s); showSpeedMenu = false },
                            trailingIcon = {
                                if (playbackSpeed == s) Icon(Icons.Default.Check, null, Modifier.size(16.dp))
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // ── Security ──────────────────────────────────────────────────────
            SettingsSectionHeader("🔒  Security")
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SettingsRow(
                    title = "App Lock & PIN",
                    subtitle = "Protect PichiNote with PIN or biometrics",
                    onClick = onSecurityClick,
                    icon = Icons.Default.Lock,
                    showArrow = true
                )
            }

            Spacer(Modifier.height(12.dp))

            // ── Storage & Backup ──────────────────────────────────────────────
            SettingsSectionHeader("💾  Storage & Backup")
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SettingsRow(
                    title = "Storage Manager",
                    subtitle = "View and manage storage usage",
                    onClick = onStorageClick,
                    icon = Icons.Default.Storage,
                    showArrow = true
                )
                SettingsRow(
                    title = "Backup & Restore",
                    subtitle = "Create or restore an encrypted backup",
                    onClick = onBackupClick,
                    icon = Icons.Default.Backup,
                    showArrow = true
                )
            }

            Spacer(Modifier.height(12.dp))

            // ── Privacy notice ────────────────────────────────────────────────
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("🔐", fontSize = 18.sp)
                    Text(
                        "Your recordings stay on this device. PichiNote never uploads, syncs, or transmits your audio anywhere. No analytics, no tracking.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // ── About ─────────────────────────────────────────────────────────
            SettingsSectionHeader("ℹ  About")
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Mini logo
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(Color(0xFF7C3AED), Color(0xFF4F46E5)))
                            )
                    ) {
                        Text("🎙", fontSize = 24.sp)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "PichiNote",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Version 1.0.0",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text(
                        "Built by Rabius Sani",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "Owner & CEO · PichiPie Lab",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "© 2026 PichiPie Lab. All rights reserved.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        "Your thoughts belong to you.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(Modifier.height(100.dp))
        }
    }
}

@Composable
fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
    )
}

@Composable
fun SettingsRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    icon: ImageVector,
    showArrow: Boolean = false
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
            ) {
                Icon(icon, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (showArrow) {
                Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: ImageVector
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth().animateContentSize()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
            ) {
                Icon(icon, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}
