@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.pichipie.pichinote.ui.screen.profile

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pichipie.pichinote.data.preferences.AppPreferences
import com.pichipie.pichinote.ui.components.LocalAvatarImage
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    preferences: AppPreferences,
    onBack: () -> Unit
) {
    val scope       = rememberCoroutineScope()
    val context     = LocalContext.current
    val userName    by preferences.userName.collectAsStateWithLifecycle(initialValue = "")
    val avatarPath  by preferences.userAvatarPath.collectAsStateWithLifecycle(initialValue = null)

    var nameField by remember(userName) { mutableStateOf(userName) }
    var saved     by remember { mutableStateOf(false) }

    // Gallery picker
    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            // Copy to app-private storage
            val destFile = java.io.File(context.filesDir, "user_avatar.jpg")
            context.contentResolver.openInputStream(it)?.use { input ->
                destFile.outputStream().use { out -> input.copyTo(out) }
            }
            scope.launch { preferences.setUserAvatarPath(destFile.absolutePath) }
        }
    }

    // Generate initials avatar color
    val initials = nameField.trim().split(" ").mapNotNull { it.firstOrNull()?.uppercaseChar()?.toString() }.take(2).joinToString("")
    val avatarGradient = Brush.linearGradient(listOf(Color(0xFF7C3AED), Color(0xFF4F46E5)))

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Profile") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
                actions = {
                    AnimatedVisibility(visible = saved) {
                        Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 16.dp))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Spacer(Modifier.height(16.dp))

            // Avatar
            Box(
                contentAlignment = Alignment.BottomEnd,
                modifier = Modifier.size(110.dp)
            ) {
                LocalAvatarImage(
                    avatarPath = avatarPath,
                    initials = initials,
                    size = 110.dp,
                    fontSize = 36.sp,
                    modifier = Modifier
                        .border(3.dp, MaterialTheme.colorScheme.primary, CircleShape)
                        .clickable { galleryLauncher.launch("image/*") }
                )

                // Camera badge
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(32.dp)
                        .clickable { galleryLauncher.launch("image/*") }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.CameraAlt, null,
                            Modifier.size(16.dp), tint = Color.White)
                    }
                }
            }

            Text(
                "Tap to change photo",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Name field
            OutlinedTextField(
                value = nameField,
                onValueChange = { nameField = it; saved = false },
                label = { Text("Your Name") },
                placeholder = { Text("e.g. Rabius Sani") },
                shape = RoundedCornerShape(16.dp),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = { Icon(Icons.Default.Person, null) }
            )

            // Save button
            Button(
                onClick = {
                    scope.launch {
                        preferences.setUserName(nameField.trim())
                        saved = true
                    }
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp),
                enabled = nameField.trim().isNotEmpty()
            ) {
                Text("Save Profile", style = MaterialTheme.typography.titleMedium)
            }

            // Privacy note
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "🔒 Your name and photo are stored only on this device. Never uploaded anywhere.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }
}
