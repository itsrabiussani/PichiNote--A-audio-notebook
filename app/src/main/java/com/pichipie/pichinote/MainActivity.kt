package com.pichipie.pichinote

import android.Manifest
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pichipie.pichinote.security.AppLockManager
import com.pichipie.pichinote.ui.navigation.PichiNoteNavGraph
import com.pichipie.pichinote.ui.theme.PichiNoteTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class MainActivity : FragmentActivity() {

    private val app get() = application as PichiNoteApp

    // POST_NOTIFICATIONS permission (Android 13+)
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { /* Permissions are handled per-feature in their Composables */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Request POST_NOTIFICATIONS for the recording foreground service notification
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            requestPermissionLauncher.launch(
                arrayOf(Manifest.permission.POST_NOTIFICATIONS)
            )
        }

        setContent {
            PichiNoteTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    // Observe AppLockManager so the NavGraph re-locks when needed
                    val isLocked by AppLockManager.isLocked.collectAsStateWithLifecycle()
                    PichiNoteNavGraph(app = app, isLocked = isLocked)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        AppLockManager.onResume()
    }

    override fun onPause() {
        super.onPause()
        AppLockManager.onPause()
    }
}
