@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.pichipie.pichinote.ui.screen.settings


import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pichipie.pichinote.util.FileSizeFormatter

@Composable
fun StorageScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit
) {
    var sortedRecordings by remember { mutableStateOf<List<com.pichipie.pichinote.data.model.Recording>>(emptyList()) }

    LaunchedEffect(Unit) {
        sortedRecordings = viewModel.getLargestRecordings()
    }

    val audioSize = viewModel.totalAudioSize
    val dbSize = viewModel.totalDbSize
    val totalSize = audioSize + dbSize

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Storage") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("PichiNote Storage", style = MaterialTheme.typography.titleMedium)
                        StorageLine("Audio recordings", FileSizeFormatter.format(audioSize))
                        StorageLine("Database", FileSizeFormatter.format(dbSize))
                        HorizontalDivider()
                        StorageLine("Total", FileSizeFormatter.format(totalSize))
                    }
                }
            }

            if (sortedRecordings.isNotEmpty()) {
                item {
                    Text("Largest Recordings", style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp))
                }
                items(sortedRecordings.take(20)) { rec ->
                    ListItem(
                        headlineContent = { Text(rec.title, maxLines = 1) },
                        supportingContent = { Text(FileSizeFormatter.format(rec.fileSizeBytes)) },
                        trailingContent = { Text(FileSizeFormatter.format(rec.fileSizeBytes),
                            style = MaterialTheme.typography.labelMedium) }
                    )
                    HorizontalDivider()
                }
            }

            item { Spacer(Modifier.height(80.dp)) }
        }
    }
}

@Composable
private fun StorageLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer)
        Text(value, style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}
