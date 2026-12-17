@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.pichipie.pichinote.ui.navigation


import android.net.Uri
import androidx.compose.runtime.*
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.pichipie.pichinote.PichiNoteApp
import com.pichipie.pichinote.security.AppLockManager
import com.pichipie.pichinote.ui.ViewModelFactory
import com.pichipie.pichinote.ui.screen.detail.RecordingDetailScreen
import com.pichipie.pichinote.ui.screen.home.HomeScreen
import com.pichipie.pichinote.ui.screen.library.LibraryScreen
import com.pichipie.pichinote.ui.screen.lock.AppLockScreen
import com.pichipie.pichinote.ui.screen.onboarding.OnboardingScreen
import com.pichipie.pichinote.ui.screen.profile.ProfileScreen
import com.pichipie.pichinote.ui.screen.recording.RecordingScreen
import com.pichipie.pichinote.ui.screen.save.SaveRecordingScreen
import com.pichipie.pichinote.ui.screen.search.SearchScreen
import com.pichipie.pichinote.ui.screen.settings.*
import com.pichipie.pichinote.ui.screen.splash.SplashScreen
import com.pichipie.pichinote.util.AudioQuality
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

@Composable
fun PichiNoteNavGraph(app: PichiNoteApp, isLocked: Boolean) {
    val navController = rememberNavController()
    val factory = remember { ViewModelFactory(app) }

    // Always start at Splash; it navigates forward after animation
    val startDestination = Screen.Splash.route

    // Compute the real post-splash destination once (used by SplashScreen callback)
    val postSplashDestination = remember {
        runBlocking {
            val hasSeenOnboarding = app.preferences.hasSeenOnboarding.first()
            val appLockEnabled    = app.preferences.isAppLockEnabled.first()
            val isPinSet          = app.preferences.isPinSet.first()
            when {
                !hasSeenOnboarding        -> Screen.Onboarding.route
                appLockEnabled && isPinSet -> Screen.AppLock.route
                else                      -> Screen.Home.route
            }
        }
    }

    // React to auto-lock: whenever isLocked flips to true (and we're not
    // already on the lock or onboarding screen), navigate to AppLock.
    LaunchedEffect(isLocked) {
        if (isLocked) {
            val current = navController.currentDestination?.route ?: ""
            val pinSet  = app.pinManager.isPinSet()
            if (pinSet &&
                current != Screen.AppLock.route &&
                current != Screen.Onboarding.route
            ) {
                navController.navigate(Screen.AppLock.route) {
                    // Keep the back-stack; user returns to where they were after unlock
                    launchSingleTop = true
                }
            }
        }
    }

    NavHost(navController = navController, startDestination = startDestination) {

        // ── Splash ─────────────────────────────────────────────────────────────
        composable(Screen.Splash.route) {
            SplashScreen(onReady = {
                navController.navigate(postSplashDestination) {
                    popUpTo(Screen.Splash.route) { inclusive = true }
                }
            })
        }

        // ── Onboarding ────────────────────────────────────────────────────────────
        composable(Screen.Onboarding.route) {
            OnboardingScreen(
                pinManager = app.pinManager,
                onGetStarted = {
                    // Sync pin-set flag in DataStore in case user set a PIN during onboarding
                    runBlocking {
                        app.preferences.setHasSeenOnboarding(true)
                        app.preferences.setPinSet(app.pinManager.isPinSet())
                    }
                    // If a PIN was set, route to App Lock so user verifies it works immediately
                    val destination = if (app.pinManager.isPinSet()) Screen.AppLock.route
                                      else Screen.Home.route
                    navController.navigate(destination) {
                        popUpTo(Screen.Onboarding.route) { inclusive = true }
                    }
                }
            )
        }

        // ── App Lock ─────────────────────────────────────────────────────────
        composable(Screen.AppLock.route) {
            val biometricEnabled = runBlocking { app.preferences.isBiometricEnabled.first() }
            AppLockScreen(
                pinManager       = app.pinManager,
                biometricHelper  = app.biometricHelper,
                biometricEnabled = biometricEnabled,
                onUnlocked = {
                    AppLockManager.unlock()
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.AppLock.route) { inclusive = true }
                    }
                }
            )
        }

        // ── Home (with bottom nav) ───────────────────────────────────────────
        composable(Screen.Home.route) {
            MainScaffold(
                app           = app,
                factory       = factory,
                navController = navController,
                startTab      = BottomNavTab.HOME
            )
        }

        composable(Screen.Library.route) {
            MainScaffold(
                app           = app,
                factory       = factory,
                navController = navController,
                startTab      = BottomNavTab.LIBRARY
            )
        }

        composable(Screen.Settings.route) {
            MainScaffold(
                app           = app,
                factory       = factory,
                navController = navController,
                startTab      = BottomNavTab.SETTINGS
            )
        }

        // ── Recording ────────────────────────────────────────────────────────
        composable(
            route = Screen.Recording.route + "?quality={quality}",
            arguments = listOf(navArgument("quality") {
                type = NavType.StringType; defaultValue = "STANDARD"
            })
        ) { backStack ->
            val qualityName = backStack.arguments?.getString("quality") ?: "STANDARD"
            val quality = AudioQuality.valueOf(qualityName)
            val vm = viewModel<com.pichipie.pichinote.ui.screen.recording.RecordingViewModel>(factory = factory)
            RecordingScreen(
                viewModel = vm,
                quality   = quality,
                onRecordingStopped = { tempPath, durationMs, q ->
                    val encoded = Uri.encode(tempPath)
                    navController.navigate("save_recording/$encoded/$durationMs/${q.name}") {
                        popUpTo(Screen.Recording.route + "?quality=$qualityName") { inclusive = true }
                    }
                },
                onCancel = { navController.popBackStack() }
            )
        }

        // ── Save Recording ───────────────────────────────────────────────────
        composable(
            route = "save_recording/{tempFilePath}/{durationMs}/{quality}",
            arguments = listOf(
                navArgument("tempFilePath") { type = NavType.StringType },
                navArgument("durationMs")   { type = NavType.LongType },
                navArgument("quality")      { type = NavType.StringType }
            )
        ) { backStack ->
            val tempPath = backStack.arguments?.getString("tempFilePath")?.let { Uri.decode(it) } ?: ""
            val duration = backStack.arguments?.getLong("durationMs") ?: 0L
            val qName    = backStack.arguments?.getString("quality") ?: "STANDARD"
            val quality  = AudioQuality.valueOf(qName)
            val vm = viewModel<com.pichipie.pichinote.ui.screen.save.SaveRecordingViewModel>(factory = factory)
            SaveRecordingScreen(
                viewModel    = vm,
                tempFilePath = tempPath,
                durationMs   = duration,
                quality      = quality,
                onSaved = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onDiscard = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        // ── Recording Detail ─────────────────────────────────────────────────
        composable(
            route = "recording_detail/{recordingId}",
            arguments = listOf(navArgument("recordingId") { type = NavType.StringType })
        ) { backStack ->
            val id = backStack.arguments?.getString("recordingId") ?: return@composable
            val vm = viewModel<com.pichipie.pichinote.ui.screen.detail.RecordingDetailViewModel>(factory = factory)
            RecordingDetailScreen(
                viewModel   = vm,
                recordingId = id,
                onBack      = { navController.popBackStack() }
            )
        }

        // ── Search ─────────────────────────────────────────────────────────────
        composable(Screen.Search.route) {
            val vm = viewModel<com.pichipie.pichinote.ui.screen.search.SearchViewModel>(factory = factory)
            SearchScreen(
                viewModel        = vm,
                onRecordingClick = { id ->
                    navController.navigate(Screen.RecordingDetail.createRoute(id))
                },
                onBack = { navController.popBackStack() }
            )
        }

        // ── Profile ────────────────────────────────────────────────────────────
        composable(Screen.Profile.route) {
            ProfileScreen(
                preferences = app.preferences,
                onBack = { navController.popBackStack() }
            )
        }

        // ── Security ─────────────────────────────────────────────────────────
        composable(Screen.Security.route) {
            val vm = viewModel<SettingsViewModel>(factory = factory)
            SecurityScreen(
                viewModel       = vm,
                biometricHelper = app.biometricHelper,
                onBack          = { navController.popBackStack() }
            )
        }

        // ── Storage ──────────────────────────────────────────────────────────
        composable(Screen.Storage.route) {
            val vm = viewModel<SettingsViewModel>(factory = factory)
            StorageScreen(viewModel = vm, onBack = { navController.popBackStack() })
        }

        // ── Backup/Restore ───────────────────────────────────────────────────
        composable(Screen.BackupRestore.route) {
            val vm = viewModel<SettingsViewModel>(factory = factory)
            BackupRestoreScreen(viewModel = vm, onBack = { navController.popBackStack() })
        }
    }
}
