package com.rezzalab.demodata.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.rezzalab.demodata.DemoDataApp
import com.rezzalab.demodata.ui.screens.AudioScreen
import com.rezzalab.demodata.ui.screens.GpsScreen
import com.rezzalab.demodata.ui.screens.LoginScreen
import com.rezzalab.demodata.ui.screens.MediaScreen
import com.rezzalab.demodata.ui.screens.NotificationsScreen
import com.rezzalab.demodata.ui.screens.ProfileScreen
import com.rezzalab.demodata.ui.screens.SyncScreen
import com.rezzalab.demodata.ui.viewmodel.AudioViewModel
import com.rezzalab.demodata.ui.viewmodel.GpsViewModel
import com.rezzalab.demodata.ui.viewmodel.MediaViewModel
import com.rezzalab.demodata.ui.viewmodel.SessionViewModel
import com.rezzalab.demodata.ui.viewmodel.SyncViewModel

private data class Tab(val route: String, val label: String, val icon: ImageVector)

@Composable
fun AppNavigation(sessionViewModel: SessionViewModel) {
    val loggedIn by sessionViewModel.isLoggedIn.collectAsStateWithLifecycle()
    if (!loggedIn) {
        LoginScreen(sessionViewModel)
        return
    }

    val app = LocalContext.current.applicationContext as DemoDataApp
    val gpsViewModel = viewModel<GpsViewModel>(factory = GpsViewModel.Factory(app.gpsRepository))
    val mediaViewModel = viewModel<MediaViewModel>(factory = MediaViewModel.Factory(app.mediaRepository))
    val audioViewModel = viewModel<AudioViewModel>(factory = AudioViewModel.Factory(app.audioRepository))
    val syncViewModel = viewModel<SyncViewModel>(
        factory = SyncViewModel.Factory(app.gpsRepository, app.mediaRepository, app.audioRepository)
    )
    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val tabs = listOf(
        Tab("gps", "GNSS", Icons.Default.Place),
        Tab("media", "Media", Icons.Default.PhotoCamera),
        Tab("audio", "Audio", Icons.Default.GraphicEq),
        Tab("notifications", "Avisos", Icons.Default.Notifications),
        Tab("sync", "Sync", Icons.Default.Sync),
        Tab("profile", "Perfil", Icons.Default.Person)
    )

    Scaffold(
        bottomBar = {
            NavigationBar {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = entry?.destination?.route == tab.route,
                        onClick = { navController.navigate(tab.route) { launchSingleTop = true } },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(navController, "gps", Modifier.padding(padding)) {
            composable("gps") { GpsScreen(gpsViewModel) }
            composable("media") { MediaScreen(mediaViewModel) }
            composable("audio") { AudioScreen(audioViewModel) }
            composable("notifications") { NotificationsScreen() }
            composable("sync") { SyncScreen(syncViewModel) }
            composable("profile") { ProfileScreen(sessionViewModel, onLogout = sessionViewModel::logout) }
        }
    }
}
