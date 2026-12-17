@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.pichipie.pichinote.ui.screen.detail

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pichipie.pichinote.ui.components.ConfirmDialog
import com.pichipie.pichinote.ui.components.StaticWaveform
import com.pichipie.pichinote.util.DateFormatter
import com.pichipie.pichinote.util.FileSizeFormatter

@Composable
fun RecordingDetailScreen(
    viewModel: RecordingDetailViewModel,
    recordingId: String,
    onBack: () -> Unit
) {
    val context       = LocalContext.current
    val detail        by viewModel.recording.collectAsStateWithLifecycle()
    val isPlaying     by viewModel.isPlaying.collectAsStateWithLifecycle()
    val positionMs    by viewModel.playbackPositionMs.collectAsStateWithLifecycle()
    val playbackSpeed by viewModel.playbackSpeed.collectAsStateWithLifecycle()
    val isLooping     by viewModel.isLooping.collectAsStateWithLifecycle()
    val sleepTimer    by viewModel.sleepTimerRemainingMs.collectAsStateWithLifecycle()
    val deleteComplete by viewModel.deleteComplete.collectAsStateWithLifecycle()
    val error         by viewModel.error.collectAsStateWithLifecycle()
    val exportStatus  by viewModel.exportStatus.collectAsStateWithLifecycle()
    val isExporting   by viewModel.isExporting.collectAsStateWithLifecycle()

    var showDeleteDialog  by remember { mutableStateOf(false) }
    var showRenameDialog  by remember { mutableStateOf(false) }
    var showNotesDialog   by remember { mutableStateOf(false) }
    var showExportMenu    by remember { mutableStateOf(false) }
    var showSleepMenu     by remember { mutableStateOf(false) }
    var renameText        by remember { mutableStateOf("") }
    var notesText         by remember { mutableStateOf("") }

    val rec = detail?.recording

    val durationMs = viewModel.getDuration().coerceAtLeast(rec?.durationMs ?: 1L)
    val progress   = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f

    // SAF launchers
    val exportM4aLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("audio/m4a")
    ) { uri -> uri?.let { viewModel.exportM4a(context, it) } }
    val exportMp3Launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("audio/mpeg")
    ) { uri -> uri?.let { viewModel.exportMp3(context, it) } }

    // Init
    LaunchedEffect(recordingId) {
        viewModel.loadRecording(recordingId)
        viewModel.initPlayer(context)
    }
    LaunchedEffect(deleteComplete) {
        if (deleteComplete) onBack()
    }
    LaunchedEffect(rec) {
        rec?.let {
            if (renameText.isEmpty()) renameText = it.title
            if (notesText.isEmpty()) notesText = it.notes ?: ""
        }
    }

    // Error snackbar
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(error) {
        error?.let { snackbarHostState.showSnackbar(it) }
    }
    LaunchedEffect(exportStatus) {
        exportStatus?.let { snackbarHostState.showSnackbar(it); viewModel.dismissExportStatus() }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
                actions = {
                    // Loop
                    IconButton(onClick = { viewModel.toggleLoop() }) {
                        Icon(
                            Icons.Default.Repeat,
                            "Loop",
                            tint = if (isLooping) MaterialTheme.colorScheme.primary
                                   else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    // Favorite
                    IconButton(onClick = { viewModel.toggleFavorite() }) {
                        Icon(
                            if (rec?.isFavorite == true) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            "Favorite",
                            tint = if (rec?.isFavorite == true) MaterialTheme.colorScheme.primary
                                   else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    // More menu
                    Box {
                        IconButton(onClick = { showExportMenu = true }) {
                            Icon(Icons.Default.MoreVert, "More")
                        }
                        DropdownMenu(expanded = showExportMenu, onDismissRequest = { showExportMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Rename") },
                                leadingIcon = { Icon(Icons.Default.Edit, null) },
                                onClick = { showExportMenu = false; showRenameDialog = true }
                            )
                            DropdownMenuItem(
                                text = { Text("Edit Notes") },
                                leadingIcon = { Icon(Icons.Default.Notes, null) },
                                onClick = { showExportMenu = false; showNotesDialog = true }
                            )
                            DropdownMenuItem(
                                text = { Text("Export as M4A") },
                                leadingIcon = { Icon(Icons.Default.FileDownload, null) },
                                onClick = {
                                    showExportMenu = false
                                    exportM4aLauncher.launch("${rec?.title ?: "recording"}.m4a")
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Export as MP3") },
                                leadingIcon = { Icon(Icons.Default.FileDownload, null) },
                                onClick = {
                                    showExportMenu = false
                                    exportMp3Launcher.launch("${rec?.title ?: "recording"}.mp3")
                                }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = { Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error) },
                                onClick = { showExportMenu = false; showDeleteDialog = true }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ── Title & metadata ─────────────────────────────────────────────
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    rec?.title ?: "Loading…",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    buildString {
                        rec?.let {
                            append(DateFormatter.fullDate(it.createdAt))
                            append(" · ")
                            append(it.audioFormat.uppercase())
                            if (it.fileSizeBytes > 0) append(" · ${FileSizeFormatter.format(it.fileSizeBytes)}")
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // ── Waveform (tappable) ──────────────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .padding(horizontal = 20.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                StaticWaveform(
                    waveformData = rec?.waveformData,
                    playbackProgress = progress,
                    modifier = Modifier.fillMaxSize().padding(vertical = 8.dp, horizontal = 4.dp),
                    barWidth = 3.dp,
                    barSpacing = 2.dp,
                    onSeek = { fraction -> viewModel.seekToFraction(fraction) }
                )
            }

            // ── Position / Duration ──────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    DateFormatter.formatDuration(positionMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                // Sleep timer countdown
                if (sleepTimer != null) {
                    Text(
                        "💤 ${DateFormatter.formatDuration(sleepTimer!!)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    DateFormatter.formatDuration(durationMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(16.dp))

            // ── Main controls ────────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Skip back 15s
                IconButton(
                    onClick = { viewModel.seekBack(15_000) },
                    modifier = Modifier.size(52.dp)
                ) {
                    Icon(Icons.Default.SkipPrevious, "Back 15s",
                        Modifier.size(32.dp),
                        tint = MaterialTheme.colorScheme.onSurface)
                }

                // Play/Pause (big)
                FilledIconButton(
                    onClick = { if (isPlaying) viewModel.pause() else viewModel.play() },
                    modifier = Modifier.size(72.dp),
                    shape = RoundedCornerShape(50)
                ) {
                    AnimatedContent(
                        targetState = isPlaying,
                        transitionSpec = { scaleIn() togetherWith scaleOut() },
                        label = "play_pause"
                    ) { playing ->
                        Icon(
                            if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                            if (playing) "Pause" else "Play",
                            Modifier.size(36.dp)
                        )
                    }
                }

                // Skip forward 15s
                IconButton(
                    onClick = { viewModel.seekForward(15_000) },
                    modifier = Modifier.size(52.dp)
                ) {
                    Icon(Icons.Default.SkipNext, "Forward 15s",
                        Modifier.size(32.dp),
                        tint = MaterialTheme.colorScheme.onSurface)
                }
            }

            Spacer(Modifier.height(20.dp))

            // ── Speed chips ──────────────────────────────────────────────────
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 20.dp)
            ) {
                listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                    FilterChip(
                        selected = playbackSpeed == speed,
                        onClick  = { viewModel.setSpeed(speed) },
                        label    = { Text("${speed}×", fontSize = 12.sp) }
                    )
                }
            }

            // ── Sleep timer button ───────────────────────────────────────────
            Box(modifier = Modifier.padding(top = 8.dp)) {
                TextButton(onClick = { showSleepMenu = true }) {
                    Icon(Icons.Default.Timer, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Sleep Timer" + if (sleepTimer != null) " (active)" else "")
                }
                DropdownMenu(expanded = showSleepMenu, onDismissRequest = { showSleepMenu = false }) {
                    listOf(
                        "15 minutes" to 15 * 60_000L,
                        "30 minutes" to 30 * 60_000L,
                        "1 hour"     to 60 * 60_000L,
                        "2 hours"    to 120 * 60_000L
                    ).forEach { (label, ms) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = { viewModel.setSleepTimer(ms); showSleepMenu = false }
                        )
                    }
                    if (sleepTimer != null) {
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Cancel timer") },
                            onClick = { viewModel.setSleepTimer(null); showSleepMenu = false }
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // ── Notes card ───────────────────────────────────────────────────
            if (!rec?.notes.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Notes, null,
                                Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary)
                            Text("Notes", style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            rec?.notes ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }

    // ── Dialogs ─────────────────────────────────────────────────────────────
    if (showDeleteDialog) {
        ConfirmDialog(
            title = "Delete this thought?",
            message = "\"${rec?.title}\" will be permanently removed. This cannot be undone.",
            onConfirm = { viewModel.delete(); showDeleteDialog = false },
            onDismiss = { showDeleteDialog = false }
        )
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Rename") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("Title") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.rename(renameText.trim())
                    showRenameDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showNotesDialog) {
        AlertDialog(
            onDismissRequest = { showNotesDialog = false },
            title = { Text("Edit Notes") },
            text = {
                OutlinedTextField(
                    value = notesText,
                    onValueChange = { notesText = it },
                    label = { Text("Notes") },
                    minLines = 4,
                    maxLines = 8
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.updateNotes(notesText)
                    showNotesDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showNotesDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (isExporting) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    }
}
