@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.pichipie.pichinote.ui.screen.recording

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pichipie.pichinote.service.RecordingService
import com.pichipie.pichinote.ui.components.WaveformVisualizer
import com.pichipie.pichinote.ui.theme.RecordRed
import com.pichipie.pichinote.util.AudioQuality
import com.pichipie.pichinote.util.DateFormatter

@Composable
fun RecordingScreen(
    viewModel: RecordingViewModel,
    quality: AudioQuality,
    onRecordingStopped: (tempFilePath: String, durationMs: Long, quality: AudioQuality) -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current

    // ── Keep screen on while this screen is visible ───────────────────────────
    DisposableEffect(Unit) {
        val window = (context as? android.app.Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // ── Permission check ──────────────────────────────────────────────────────
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
                    == PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionDeniedPermanently by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (!granted) permissionDeniedPermanently = true
    }

    // If no permission, request it immediately and show rationale
    if (!hasPermission) {
        LaunchedEffect(Unit) {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
        PermissionDeniedScreen(
            permanent = permissionDeniedPermanently,
            onOpenSettings = {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                    }
                )
            },
            onRetry = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
            onCancel = onCancel
        )
        return
    }

    // ── Bind + start (runs once; service connection triggers recording) ────────
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    DisposableEffect(Unit) {
        viewModel.bindAndStart(context, quality)
        onDispose {
            // Only unbind if recording is no longer active (screen rotate etc.)
            // If still recording, the service keeps itself alive.
        }
    }

    // Navigate away when recording is done
    LaunchedEffect(state) {
        if (state is RecordingService.RecordingState.Stopped) {
            val s = state as RecordingService.RecordingState.Stopped
            viewModel.safeUnbind(context)
            viewModel.resetToIdle()
            onRecordingStopped(s.tempFilePath, s.durationMs, s.quality)
        }
    }

    // Live waveform
    val amplitudeList = remember { mutableStateListOf<Float>() }
    LaunchedEffect(state) {
        if (state is RecordingService.RecordingState.Recording) {
            val amp = (state as RecordingService.RecordingState.Recording).amplitudeNorm
            amplitudeList.add(amp)
            if (amplitudeList.size > 80) amplitudeList.removeAt(0)
        }
    }

    val isRecording = state is RecordingService.RecordingState.Recording
    val isPaused   = state is RecordingService.RecordingState.Paused
    val isError    = state is RecordingService.RecordingState.Error
    val isStarting = state is RecordingService.RecordingState.Idle

    val durationMs = when (state) {
        is RecordingService.RecordingState.Recording -> (state as RecordingService.RecordingState.Recording).durationMs
        is RecordingService.RecordingState.Paused    -> (state as RecordingService.RecordingState.Paused).durationMs
        else -> 0L
    }

    // ── UI ────────────────────────────────────────────────────────────────────

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                viewModel.cancelAndUnbind(context)
                onCancel()
            }) {
                Icon(Icons.Default.Close, "Cancel recording")
            }
            Text("Recording", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.width(48.dp))
        }

        // Timer
        Text(
            text = DateFormatter.formatDuration(durationMs),
            style = MaterialTheme.typography.displayMedium.copy(
                fontFamily = FontFamily.Monospace,
                fontSize = 56.sp
            ),
            color = when {
                isPaused -> MaterialTheme.colorScheme.onSurfaceVariant
                isError  -> MaterialTheme.colorScheme.error
                else     -> MaterialTheme.colorScheme.onBackground
            }
        )

        // Waveform
        WaveformVisualizer(
            amplitudes = if (isRecording) amplitudeList.toList() else emptyList(),
            isRecording = isRecording,
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp)
                .padding(horizontal = 8.dp)
        )

        // Status chip
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = when {
                isError    -> MaterialTheme.colorScheme.errorContainer
                isRecording -> RecordRed.copy(alpha = 0.15f)
                else        -> MaterialTheme.colorScheme.surfaceVariant
            }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                when {
                    isError -> {
                        val msg = (state as RecordingService.RecordingState.Error).message
                        Text("⚠ $msg",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error)
                    }
                    isStarting -> {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text("Starting…",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    isRecording -> {
                        PulsingDot()
                        Text("Recording",
                            style = MaterialTheme.typography.labelLarge,
                            color = RecordRed)
                    }
                    isPaused -> Text("⏸ Paused",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalButton(
                onClick = {
                    if (isRecording) viewModel.pauseRecording()
                    else if (isPaused) viewModel.resumeRecording()
                },
                modifier = Modifier.size(56.dp),
                contentPadding = PaddingValues(0.dp),
                enabled = isRecording || isPaused
            ) {
                Icon(
                    imageVector = if (isRecording) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isRecording) "Pause" else "Resume"
                )
            }

            Button(
                onClick = { viewModel.stopRecording() },
                modifier = Modifier
                    .height(56.dp)
                    .width(120.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RecordRed),
                shape = RoundedCornerShape(16.dp),
                enabled = isRecording || isPaused
            ) {
                Icon(Icons.Default.Stop, contentDescription = "Stop")
                Spacer(Modifier.width(8.dp))
                Text("Stop")
            }
        }

        Spacer(Modifier.height(48.dp))
    }
}

// ── Permission denied screen ──────────────────────────────────────────────────

@Composable
private fun PermissionDeniedScreen(
    permanent: Boolean,
    onOpenSettings: () -> Unit,
    onRetry: () -> Unit,
    onCancel: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.Mic, null,
            modifier = Modifier.size(72.dp),
            tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(24.dp))
        Text("Microphone Access Needed",
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        Text(
            if (permanent)
                "Please open Settings and grant the Microphone permission to PichiNote."
            else
                "PichiNote needs microphone access to record your thoughts. Recordings are stored only on this device.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(32.dp))
        if (permanent) {
            Button(onClick = onOpenSettings,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp)) {
                Text("Open Settings")
            }
        } else {
            Button(onClick = onRetry,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp)) {
                Text("Grant Permission")
            }
        }
        Spacer(Modifier.height(12.dp))
        TextButton(onClick = onCancel) { Text("Go Back") }
    }
}

// ── Pulsing dot ───────────────────────────────────────────────────────────────

@Composable
private fun PulsingDot() {
    val infiniteTransition = rememberInfiniteTransition(label = "dot")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 1f, targetValue = 0.2f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "dot_alpha"
    )
    Canvas(modifier = Modifier.size(8.dp)) {
        drawCircle(color = RecordRed.copy(alpha = alpha))
    }
}
