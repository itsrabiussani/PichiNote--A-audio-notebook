@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.pichipie.pichinote.ui.screen.onboarding

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pichipie.pichinote.security.PinManager

/**
 * Multi-step onboarding:
 *   Step 0 — Welcome / privacy intro
 *   Step 1 — Microphone permission request
 *   Step 2 — PIN setup (optional but encouraged)
 */
@Composable
fun OnboardingScreen(
    pinManager: PinManager,
    onGetStarted: () -> Unit
) {
    var step by remember { mutableStateOf(0) }

    AnimatedContent(
        targetState = step,
        transitionSpec = {
            slideInHorizontally(tween(300)) { it } + fadeIn(tween(300)) togetherWith
                    slideOutHorizontally(tween(300)) { -it } + fadeOut(tween(300))
        },
        label = "onboarding"
    ) { currentStep ->
        when (currentStep) {
            0 -> WelcomePage(onNext = { step = 1 })
            1 -> MicPermissionPage(onNext = { step = 2 })
            2 -> PinSetupPage(pinManager = pinManager, onFinish = onGetStarted)
        }
    }
}

// ── Step 0: Welcome ───────────────────────────────────────────────────────────

@Composable
private fun WelcomePage(onNext: () -> Unit) {
    val features = listOf(
        "🔒  Stored only on this device",
        "📡  Works offline — no internet needed",
        "👤  No account required",
        "☁️  No uploads — ever",
        "🔑  Encrypted at rest",
        "🗑️  You control your recordings"
    )

    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(Modifier.height(24.dp))

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("🎙️", fontSize = 72.sp)
            Spacer(Modifier.height(24.dp))
            Text(
                "Welcome to PichiNote",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Your private audio notebook.",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                features.forEach { feature ->
                    Text(feature, style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Button(
                onClick = onNext,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Get Started", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

// ── Step 1: Microphone permission ─────────────────────────────────────────────

@Composable
private fun MicPermissionPage(onNext: () -> Unit) {
    var granted by remember { mutableStateOf(false) }
    var asked   by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        granted = isGranted
        asked   = true
        if (isGranted) onNext()
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.Mic,
            contentDescription = null,
            modifier = Modifier.size(80.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(24.dp))
        Text(
            "Microphone Access",
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "PichiNote needs microphone access to record your thoughts.\n\nYour voice recordings are stored only on this device and are fully encrypted.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(32.dp))

        if (asked && !granted) {
            // Denied — explain and let them proceed anyway (they'll see permission UI on record)
            Text(
                "You can grant this permission later from Settings > Apps > PichiNote.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
            OutlinedButton(
                onClick = onNext,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Continue Anyway")
            }
        } else {
            Button(
                onClick = { launcher.launch(Manifest.permission.RECORD_AUDIO) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Allow Microphone Access")
            }
            Spacer(Modifier.height(12.dp))
            TextButton(onClick = onNext) {
                Text("Skip for now", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// ── Step 2: PIN setup ─────────────────────────────────────────────────────────

@Composable
private fun PinSetupPage(pinManager: PinManager, onFinish: () -> Unit) {
    var pinStep    by remember { mutableStateOf(0) } // 0=enter, 1=confirm
    var pinInput   by remember { mutableStateOf("") }
    var pinConfirm by remember { mutableStateOf("") }
    var pinError   by remember { mutableStateOf<String?>(null) }
    var pinSaved   by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.Lock,
            contentDescription = null,
            modifier = Modifier.size(80.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(24.dp))

        if (pinSaved) {
            Text("🎉 PIN set!", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            Text(
                "Your app is now protected. You can manage security settings any time in Settings → Security.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(32.dp))
            Button(
                onClick = onFinish,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Start Using PichiNote")
            }
        } else {
            Text(
                if (pinStep == 0) "Set a PIN" else "Confirm your PIN",
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "Protect PichiNote with a 4–8 digit PIN. You can also use biometrics once your PIN is set.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))

            OutlinedTextField(
                value = if (pinStep == 0) pinInput else pinConfirm,
                onValueChange = { v ->
                    if (v.all { it.isDigit() } && v.length <= 8) {
                        if (pinStep == 0) pinInput = v else pinConfirm = v
                    }
                    pinError = null
                },
                label = { Text(if (pinStep == 0) "Enter PIN" else "Confirm PIN") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                isError = pinError != null,
                supportingText = pinError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = {
                    if (pinStep == 0) {
                        if (pinInput.length < 4) {
                            pinError = "PIN must be at least 4 digits"
                        } else {
                            pinStep = 1
                        }
                    } else {
                        if (pinInput == pinConfirm) {
                            pinManager.setPin(pinInput)
                            pinSaved = true
                        } else {
                            pinError = "PINs do not match"
                            pinConfirm = ""
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (pinStep == 0) "Next" else "Save PIN")
            }

            Spacer(Modifier.height(12.dp))
            TextButton(onClick = onFinish) {
                Text("Skip — set PIN later", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
