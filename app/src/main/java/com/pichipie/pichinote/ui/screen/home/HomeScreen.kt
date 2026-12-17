@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.pichipie.pichinote.ui.screen.home

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pichipie.pichinote.data.model.RecordingWithDetails
import com.pichipie.pichinote.ui.components.ConfirmDialog
import com.pichipie.pichinote.ui.components.LocalAvatarImage
import com.pichipie.pichinote.ui.components.RecordButton
import com.pichipie.pichinote.ui.components.RecordingCard
import com.pichipie.pichinote.util.DateFormatter

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onStartRecording: () -> Unit,
    onRecordingClick: (String) -> Unit,
    onSearchClick: () -> Unit,
    onProfileClick: () -> Unit = {}
) {
    val recentRecordings by viewModel.recentRecordings.collectAsStateWithLifecycle()
    val totalCount       by viewModel.totalCount.collectAsStateWithLifecycle()
    val totalDurationMs  by viewModel.totalDurationMs.collectAsStateWithLifecycle()
    val clockText        by viewModel.clockText.collectAsStateWithLifecycle()
    val greetingEmoji    by viewModel.greetingEmoji.collectAsStateWithLifecycle()
    val greetingWord     by viewModel.greetingWord.collectAsStateWithLifecycle()
    val userName         by viewModel.userName.collectAsStateWithLifecycle()
    val avatarPath       by viewModel.userAvatarPath.collectAsStateWithLifecycle()

    var deleteTarget by remember { mutableStateOf<RecordingWithDetails?>(null) }

    // Record button pulse animation
    val infiniteTransition = rememberInfiniteTransition(label = "rec_idle")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f, targetValue = 1.04f,
        animationSpec = infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )

    val displayName = userName.ifBlank { "there" }
    val initials = userName.trim().split(" ")
        .mapNotNull { it.firstOrNull()?.uppercaseChar()?.toString() }
        .take(2).joinToString("")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 100.dp)
    ) {
        // ── Header ────────────────────────────────────────────────────────────
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                MaterialTheme.colorScheme.background
                            )
                        )
                    )
                    .padding(horizontal = 20.dp)
                    .padding(top = 56.dp, bottom = 20.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Greeting + clock
                        Column {
                            AnimatedContent(
                                targetState = "$greetingEmoji $greetingWord,",
                                transitionSpec = { fadeIn(tween(400)) togetherWith fadeOut(tween(200)) },
                                label = "greeting"
                            ) { text ->
                                Text(
                                    text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                displayName,
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground
                            )

                            Spacer(Modifier.height(6.dp))

                            // Live 12-hour clock
                            AnimatedContent(
                                targetState = clockText,
                                transitionSpec = {
                                    slideInVertically { -it } + fadeIn() togetherWith
                                    slideOutVertically { it } + fadeOut()
                                },
                                label = "clock"
                            ) { time ->
                                Text(
                                    time,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Light,
                                    color = MaterialTheme.colorScheme.primary,
                                    letterSpacing = 1.sp
                                )
                            }
                        }

                        // Avatar
                        LocalAvatarImage(
                            avatarPath = avatarPath,
                            initials = initials,
                            size = 56.dp,
                            fontSize = 18.sp,
                            modifier = Modifier
                                .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                .clickable { onProfileClick() }
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    // Stats strip
                    if (totalCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(20.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatItem("🎙", "$totalCount", "recordings")
                                Box(Modifier.size(width = 1.dp, height = 28.dp)
                                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)))
                                StatItem("⏱", DateFormatter.formatDurationShort(totalDurationMs), "total")
                            }
                        }
                    }
                }
            }
        }

        // ── Search bar ────────────────────────────────────────────────────────
        item {
            Surface(
                onClick = onSearchClick,
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Default.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "Search thoughts…",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        // ── Record button card ────────────────────────────────────────────────
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .scale(pulseScale)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    RecordButton(isRecording = false, onClick = onStartRecording)
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "Record a Thought",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        "Tap to start recording",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        // ── Recent recordings ─────────────────────────────────────────────────
        if (recentRecordings.isNotEmpty()) {
            item {
                Text(
                    "Recent Thoughts",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                Spacer(Modifier.height(8.dp))
            }

            items(recentRecordings, key = { it.recording.id }) { item ->
                Box(modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .animateItem(fadeInSpec = tween(300), placementSpec = spring())) {
                    RecordingCard(
                        item = item,
                        onClick = { onRecordingClick(item.recording.id) },
                        onFavoriteToggle = { viewModel.toggleFavorite(item.recording.id, item.recording.isFavorite) },
                        onDelete = { deleteTarget = item },
                        onArchive = {}
                    )
                }
                Spacer(Modifier.height(10.dp))
            }
        } else {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🎙️", fontSize = 52.sp)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "No recordings yet.\nTap the button above to capture your first thought.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }

    // Delete confirmation
    deleteTarget?.let { target ->
        ConfirmDialog(
            title = "Delete this thought?",
            message = "\"${target.recording.title}\" will be permanently removed. This cannot be undone.",
            onConfirm = { viewModel.deleteRecording(target.recording); deleteTarget = null },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun StatItem(emoji: String, value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(emoji, fontSize = 14.sp)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        Text(label, style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
