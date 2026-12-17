@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.pichipie.pichinote.ui.screen.settings


import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pichipie.pichinote.data.preferences.AppPreferences
import com.pichipie.pichinote.security.BiometricHelper

@Composable
fun SecurityScreen(
    viewModel: SettingsViewModel,
    biometricHelper: BiometricHelper,
    onBack: () -> Unit
) {
    val appLockEnabled by viewModel.appLockEnabled.collectAsStateWithLifecycle()
    val biometricEnabled by viewModel.biometricEnabled.collectAsStateWithLifecycle()
    val autoLockDelay by viewModel.autoLockDelay.collectAsStateWithLifecycle()
    val isPinSet by viewModel.isPinSet.collectAsStateWithLifecycle()

    var showSetPinDialog by remember { mutableStateOf(false) }
    var pinStep by remember { mutableStateOf(0) } // 0=enter, 1=confirm
    var pinInput by remember { mutableStateOf("") }
    var pinConfirm by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }

    val biometricAvailable = biometricHelper.checkAvailability() == BiometricHelper.Availability.AVAILABLE

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Security") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(Modifier.height(8.dp))

            // App Lock toggle
            SettingsSwitchRow(
                title = "App Lock",
                subtitle = if (appLockEnabled) "PichiNote is locked" else "PichiNote is unlocked",
                checked = appLockEnabled,
                onCheckedChange = { viewModel.setAppLockEnabled(it) },
                icon = Icons.Default.Lock
            )

            if (appLockEnabled) {
                // PIN
                SettingsRow(
                    title = if (isPinSet) "Change PIN" else "Set PIN",
                    subtitle = if (isPinSet) "PIN is set" else "No PIN set",
                    onClick = { showSetPinDialog = true },
                    icon = Icons.Default.Pin,
                    showArrow = true
                )

                // Biometric
                if (biometricAvailable) {
                    SettingsSwitchRow(
                        title = "Biometric Unlock",
                        subtitle = "Use fingerprint or face",
                        checked = biometricEnabled,
                        onCheckedChange = { viewModel.setBiometricEnabled(it) },
                        icon = Icons.Default.Fingerprint
                    )
                }

                // Auto-lock timing
                SettingsSectionHeader("Auto-lock")
                val delays = listOf(
                    AppPreferences.LOCK_IMMEDIATELY to "Immediately",
                    AppPreferences.LOCK_1_MIN to "After 1 minute",
                    AppPreferences.LOCK_5_MIN to "After 5 minutes"
                )
                delays.forEach { (delay, label) ->
                    Surface(
                        onClick = { viewModel.setAutoLockDelay(delay) },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(label, style = MaterialTheme.typography.bodyLarge)
                            if (autoLockDelay == delay) {
                                Icon(Icons.Default.Check, null,
                                    tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(80.dp))
        }
    }

    // PIN setup dialog
    if (showSetPinDialog) {
        AlertDialog(
            onDismissRequest = {
                showSetPinDialog = false
                pinInput = ""
                pinConfirm = ""
                pinStep = 0
                pinError = null
            },
            title = { Text(if (pinStep == 0) "Set PIN" else "Confirm PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (pinStep == 0) "Enter a PIN (4–8 digits)"
                        else "Enter the PIN again to confirm"
                    )
                    OutlinedTextField(
                        value = if (pinStep == 0) pinInput else pinConfirm,
                        onValueChange = { v ->
                            if (v.all { it.isDigit() } && v.length <= 8) {
                                if (pinStep == 0) pinInput = v else pinConfirm = v
                            }
                            pinError = null
                        },
                        label = { Text("PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.NumberPassword
                        ),
                        isError = pinError != null,
                        supportingText = pinError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (pinStep == 0) {
                        if (pinInput.length < 4) {
                            pinError = "PIN must be at least 4 digits"
                        } else {
                            pinStep = 1
                        }
                    } else {
                        if (pinInput == pinConfirm) {
                            viewModel.setPin(pinInput)
                            showSetPinDialog = false
                            pinInput = ""
                            pinConfirm = ""
                            pinStep = 0
                        } else {
                            pinError = "PINs do not match"
                            pinConfirm = ""
                        }
                    }
                }) { Text(if (pinStep == 0) "Next" else "Save") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showSetPinDialog = false
                    pinInput = ""
                    pinConfirm = ""
                    pinStep = 0
                    pinError = null
                }) { Text("Cancel") }
            }
        )
    }
}
