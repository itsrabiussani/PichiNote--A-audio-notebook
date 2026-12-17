package com.pichipie.pichinote.ui.screen.lock

import androidx.biometric.BiometricPrompt
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.pichipie.pichinote.security.BiometricHelper
import com.pichipie.pichinote.security.PinManager

@Composable
fun AppLockScreen(
    pinManager: PinManager,
    biometricHelper: BiometricHelper,
    biometricEnabled: Boolean,
    onUnlocked: () -> Unit
) {
    val context = LocalContext.current
    var enteredPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Get the actual stored PIN length so we know when to auto-verify
    val storedPinLength = remember { pinManager.getPinLength() }

    // Try biometric immediately on first composition if enabled and available
    LaunchedEffect(Unit) {
        if (biometricEnabled &&
            biometricHelper.checkAvailability() == BiometricHelper.Availability.AVAILABLE) {
            val activity = context as? FragmentActivity ?: return@LaunchedEffect
            biometricHelper.authenticate(
                activity = activity,
                onSuccess = onUnlocked,
                onError = { /* silent — user can tap fingerprint button to retry */ }
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(Modifier.height(48.dp))

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("🔒", fontSize = 48.sp)
            Spacer(Modifier.height(16.dp))
            Text(
                "PichiNote",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                "Enter your PIN",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // PIN dots — show exactly as many as the stored PIN length (max 8)
            val dotCount = if (storedPinLength > 0) storedPinLength.coerceIn(4, 8) else 4
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(dotCount) { i ->
                    val filled = i < enteredPin.length
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(
                                if (filled) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Error message
            AnimatedVisibility(visible = errorMessage != null) {
                Text(
                    errorMessage ?: "",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.height(32.dp))

            // Number pad
            val keys = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("biometric", "0", "back")
            )

            keys.forEach { row ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    row.forEach { key ->
                        when (key) {
                            "back" -> PinKey(
                                content = {
                                    Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Delete")
                                },
                                onClick = {
                                    if (enteredPin.isNotEmpty()) {
                                        enteredPin = enteredPin.dropLast(1)
                                        errorMessage = null
                                    }
                                }
                            )
                            "biometric" -> {
                                if (biometricEnabled &&
                                    biometricHelper.checkAvailability() == BiometricHelper.Availability.AVAILABLE) {
                                    PinKey(
                                        content = {
                                            Icon(Icons.Default.Fingerprint, contentDescription = "Biometric")
                                        },
                                        onClick = {
                                            val activity = context as? FragmentActivity ?: return@PinKey
                                            biometricHelper.authenticate(
                                                activity = activity,
                                                onSuccess = onUnlocked,
                                                onError = { msg -> errorMessage = msg }
                                            )
                                        }
                                    )
                                } else {
                                    Spacer(Modifier.size(72.dp))
                                }
                            }
                            else -> PinKey(
                                content = {
                                    Text(key, style = MaterialTheme.typography.headlineSmall)
                                },
                                onClick = {
                                    if (enteredPin.length < 8) {
                                        val newPin = enteredPin + key
                                        enteredPin = newPin
                                        errorMessage = null

                                        // Auto-verify as soon as we have the full PIN length
                                        if (newPin.length >= storedPinLength && storedPinLength >= 4) {
                                            if (pinManager.verifyPin(newPin)) {
                                                onUnlocked()
                                            } else {
                                                errorMessage = "Incorrect PIN"
                                                enteredPin = ""
                                                // Launch shake coroutine safely
                                            }
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun PinKey(content: @Composable () -> Unit, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.size(72.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            content()
        }
    }
}
