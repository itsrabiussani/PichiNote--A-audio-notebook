@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.pichipie.pichinote.ui.screen.library


import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pichipie.pichinote.data.repository.SortOrder
import com.pichipie.pichinote.ui.components.ConfirmDialog
import com.pichipie.pichinote.ui.components.RecordingCard

@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel,
    onRecordingClick: (String) -> Unit
) {
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()
    val recordings by viewModel.recordings.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val selectedCategoryId by viewModel.selectedCategoryId.collectAsStateWithLifecycle()

    var showSortMenu by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<com.pichipie.pichinote.data.model.RecordingWithDetails?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header
        TopAppBar(
            title = { Text("Library") },
            actions = {
                Box {
                    IconButton(onClick = { showSortMenu = true }) {
                        Icon(Icons.Default.Sort, "Sort")
                    }
                    DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                        SortOrder.entries.forEach { order ->
                            DropdownMenuItem(
                                text = { Text(order.displayName()) },
                                onClick = { viewModel.setSortOrder(order); showSortMenu = false },
                                trailingIcon = {
                                    if (sortOrder == order) {
                                        Icon(Icons.Default.Sort, null, modifier = Modifier.size(16.dp))
                                    }
                                }
                            )
                        }
                    }
                }
            }
        )

        // Tab row
        ScrollableTabRow(
            selectedTabIndex = LibraryTab.entries.indexOf(activeTab),
            edgePadding = 16.dp
        ) {
            LibraryTab.entries.forEach { tab ->
                Tab(
                    selected = activeTab == tab,
                    onClick = { viewModel.setTab(tab) },
                    text = { Text(tab.displayName()) }
                )
            }
        }

        // Category sub-filter (only for CATEGORIES tab)
        if (activeTab == LibraryTab.CATEGORIES) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categories) { cat ->
                    FilterChip(
                        selected = selectedCategoryId == cat.id,
                        onClick = {
                            viewModel.selectCategory(if (selectedCategoryId == cat.id) null else cat.id)
                        },
                        label = { Text("${cat.emoji} ${cat.name}") }
                    )
                }
            }
        }

        // Recordings list
        if (recordings.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("📭", fontSize = 48.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "No recordings here yet",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(recordings, key = { it.recording.id }) { item ->
                    RecordingCard(
                        item = item,
                        onClick = { onRecordingClick(item.recording.id) },
                        onFavoriteToggle = { viewModel.toggleFavorite(item.recording.id, item.recording.isFavorite) },
                        onDelete = { deleteTarget = item },
                        onArchive = {}
                    )
                }
                item { Spacer(Modifier.height(80.dp)) }
            }
        }
    }

    deleteTarget?.let { target ->
        ConfirmDialog(
            title = "Delete this thought?",
            message = "\"${target.recording.title}\" will be permanently removed. This cannot be undone.",
            onConfirm = { viewModel.delete(target.recording); deleteTarget = null },
            onDismiss = { deleteTarget = null }
        )
    }
}

private fun LibraryTab.displayName() = when (this) {
    LibraryTab.ALL        -> "All"
    LibraryTab.FAVORITES  -> "⭐ Favorites"
    LibraryTab.ARCHIVED   -> "📦 Archived"
    LibraryTab.CATEGORIES -> "📁 Categories"
}

private fun SortOrder.displayName() = when (this) {
    SortOrder.NEWEST           -> "Newest"
    SortOrder.OLDEST           -> "Oldest"
    SortOrder.LONGEST          -> "Longest"
    SortOrder.SHORTEST         -> "Shortest"
    SortOrder.LARGEST          -> "Largest"
    SortOrder.RECENTLY_MODIFIED -> "Recently Modified"
}
