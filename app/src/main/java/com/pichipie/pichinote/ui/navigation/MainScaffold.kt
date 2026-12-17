@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.pichipie.pichinote.ui.navigation


import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.pichipie.pichinote.PichiNoteApp
import com.pichipie.pichinote.data.preferences.AppPreferences
import com.pichipie.pichinote.ui.ViewModelFactory
import com.pichipie.pichinote.ui.screen.home.HomeScreen
import com.pichipie.pichinote.ui.screen.library.LibraryScreen
import com.pichipie.pichinote.ui.screen.settings.SettingsScreen
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

enum class BottomNavTab { HOME, LIBRARY, SETTINGS }

data class BottomNavItem(
    val tab: BottomNavTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

val bottomNavItems = listOf(
    BottomNavItem(BottomNavTab.HOME,     "Home",    Icons.Filled.Home,         Icons.Outlined.Home),
    BottomNavItem(BottomNavTab.LIBRARY,  "Library", Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic),
    BottomNavItem(BottomNavTab.SETTINGS, "Settings",Icons.Filled.Settings,     Icons.Outlined.Settings)
)

@Composable
fun MainScaffold(
    app: PichiNoteApp,
    factory: ViewModelFactory,
    navController: NavController,
    startTab: BottomNavTab
) {
    var selectedTab by remember { mutableStateOf(startTab) }

    // Read default quality from preferences
    val defaultQuality = remember {
        runBlocking { app.preferences.audioQuality.first() }
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                bottomNavItems.forEach { item ->
                    NavigationBarItem(
                        selected = selectedTab == item.tab,
                        onClick  = { selectedTab = item.tab },
                        icon = {
                            Icon(
                                imageVector = if (selectedTab == item.tab) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.label
                            )
                        },
                        label = { Text(item.label) }
                    )
                }
            }
        },
        floatingActionButton = {
            if (selectedTab == BottomNavTab.HOME || selectedTab == BottomNavTab.LIBRARY) {
                // Quick record FAB on Home and Library
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (selectedTab) {
                BottomNavTab.HOME -> {
                    val vm = viewModel<com.pichipie.pichinote.ui.screen.home.HomeViewModel>(factory = factory)
                    HomeScreen(
                        viewModel        = vm,
                        onStartRecording = {
                            navController.navigate(Screen.Recording.route + "?quality=$defaultQuality")
                        },
                        onRecordingClick = { id ->
                            navController.navigate(Screen.RecordingDetail.createRoute(id))
                        },
                        onSearchClick   = { navController.navigate(Screen.Search.route) },
                        onProfileClick  = { navController.navigate(Screen.Profile.route) }
                    )
                }
                BottomNavTab.LIBRARY -> {
                    val vm = viewModel<com.pichipie.pichinote.ui.screen.library.LibraryViewModel>(factory = factory)
                    LibraryScreen(
                        viewModel        = vm,
                        onRecordingClick = { id ->
                            navController.navigate(Screen.RecordingDetail.createRoute(id))
                        }
                    )
                }
                BottomNavTab.SETTINGS -> {
                    val vm = viewModel<com.pichipie.pichinote.ui.screen.settings.SettingsViewModel>(factory = factory)
                    SettingsScreen(
                        viewModel       = vm,
                        onSecurityClick = { navController.navigate(Screen.Security.route) },
                        onStorageClick  = { navController.navigate(Screen.Storage.route) },
                        onBackupClick   = { navController.navigate(Screen.BackupRestore.route) },
                        onProfileClick  = { navController.navigate(Screen.Profile.route) }
                    )
                }
            }
        }
    }
}
