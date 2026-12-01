package io.appfactory.labelray.ui

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.appfactory.labelray.AppContainer
import io.appfactory.labelray.MainActivity
import io.appfactory.labelray.data.preferences.UserSettings
import io.appfactory.labelray.domain.model.ScanMode
import io.appfactory.labelray.ui.screens.compare.CompareScreen
import io.appfactory.labelray.ui.screens.compare.CompareViewModel
import io.appfactory.labelray.ui.screens.profiles.ProfilesScreen
import io.appfactory.labelray.ui.screens.profiles.ProfilesViewModel
import io.appfactory.labelray.ui.screens.scan.ScanScreen
import io.appfactory.labelray.ui.screens.scan.ScanViewModel
import io.appfactory.labelray.ui.screens.settings.SettingsScreen
import io.appfactory.labelray.ui.screens.settings.SettingsViewModel
import io.appfactory.labelray.ui.theme.LabelRayTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

@Composable
fun LabelRayApp(
    container: AppContainer,
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact,
    launchModeSignal: StateFlow<String?> = MutableStateFlow(null),
    sharedImageUriSignal: StateFlow<Uri?> = MutableStateFlow(null),
    sharedTextSignal: StateFlow<String?> = MutableStateFlow(null),
    onConsumeLaunchIntent: () -> Unit = {},
) {
    val settings by container.preferencesRepository.settings.collectAsStateWithLifecycle(UserSettings())
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: LabelRayDestination.SCAN.route

    val scanViewModel: ScanViewModel = viewModel(factory = ScanViewModel.factory(container))
    val compareViewModel: CompareViewModel = viewModel(factory = CompareViewModel.factory(container))
    val profilesViewModel: ProfilesViewModel = viewModel(factory = ProfilesViewModel.factory(container))
    val settingsViewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.factory(container))

    HandleIncomingLaunchSignals(
        launchModeSignal = launchModeSignal,
        sharedImageUriSignal = sharedImageUriSignal,
        sharedTextSignal = sharedTextSignal,
        scanViewModel = scanViewModel,
        navController = navController,
        onConsumeLaunchIntent = onConsumeLaunchIntent,
    )

    val useRail = widthSizeClass != WindowWidthSizeClass.Compact

    LabelRayTheme(
        themePreference = settings.themePreference,
        useDynamicColor = settings.useDynamicColor,
    ) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!useRail) {
                    LabelRayBottomBar(currentRoute) { navController.navigateSingleTop(it) }
                }
            },
        ) { innerPadding ->
            Row(
                modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .displayCutoutPadding(),
            ) {
                if (useRail) {
                    LabelRayNavigationRail(currentRoute) { navController.navigateSingleTop(it) }
                }
                val contentPaneModifier =
                    if (useRail) {
                        Modifier.weight(1f).fillMaxSize().navigationBarsPadding()
                    } else {
                        Modifier.weight(1f).fillMaxSize()
                    }
                Box(modifier = contentPaneModifier) {
                    NavHost(navController = navController, startDestination = LabelRayDestination.SCAN.route) {
                        composable(LabelRayDestination.SCAN.route) {
                            ScanScreen(
                                viewModel = scanViewModel,
                                widthSizeClass = widthSizeClass,
                                onNavigateToProfiles = {
                                    navController.navigateSingleTop(LabelRayDestination.PROFILES.route)
                                },
                            )
                        }
                        composable(LabelRayDestination.COMPARE.route) { CompareScreen(compareViewModel) }
                        composable(LabelRayDestination.PROFILES.route) { ProfilesScreen(profilesViewModel) }
                        composable(LabelRayDestination.SETTINGS.route) { SettingsScreen(settingsViewModel) }
                    }
                }
            }
        }
    }
}

@Composable
private fun HandleIncomingLaunchSignals(
    launchModeSignal: StateFlow<String?>,
    sharedImageUriSignal: StateFlow<Uri?>,
    sharedTextSignal: StateFlow<String?>,
    scanViewModel: ScanViewModel,
    navController: NavHostController,
    onConsumeLaunchIntent: () -> Unit,
) {
    val context = LocalContext.current
    val launchMode by launchModeSignal.collectAsStateWithLifecycle()
    val sharedUri by sharedImageUriSignal.collectAsStateWithLifecycle()
    val sharedText by sharedTextSignal.collectAsStateWithLifecycle()

    LaunchedEffect(launchMode, sharedUri, sharedText) {
        var handled = false
        when (launchMode) {
            MainActivity.MODE_SCAN_FOOD -> {
                scanViewModel.dispatch(
                    io.appfactory.labelray.ui.screens.scan.ScanAction.LaunchLiveMode(ScanMode.FOOD),
                )
                navController.navigateSingleTop(LabelRayDestination.SCAN.route)
                handled = true
            }
            MainActivity.MODE_SCAN_COSMETIC -> {
                scanViewModel.dispatch(
                    io.appfactory.labelray.ui.screens.scan.ScanAction.LaunchLiveMode(ScanMode.COSMETIC_INCI),
                )
                navController.navigateSingleTop(LabelRayDestination.SCAN.route)
                handled = true
            }
            MainActivity.MODE_SWITCH_PROFILE -> {
                navController.navigateSingleTop(LabelRayDestination.PROFILES.route)
                handled = true
            }
        }
        sharedUri?.let { uri ->
            scanViewModel.analyzeImageUri(context, uri)
            navController.navigateSingleTop(LabelRayDestination.SCAN.route)
            handled = true
        }
        sharedText?.let { raw ->
            scanViewModel.dispatch(
                io.appfactory.labelray.ui.screens.scan.ScanAction.AnalyzeCustomText(raw, "Shared Text"),
            )
            navController.navigateSingleTop(LabelRayDestination.SCAN.route)
            handled = true
        }
        if (handled) onConsumeLaunchIntent()
    }
}

@Composable
private fun LabelRayBottomBar(
    currentRoute: String,
    onNavigate: (String) -> Unit,
) {
    NavigationBar {
        for (dest in LabelRayDestination.entries) {
            NavigationBarItem(
                selected = currentRoute == dest.route,
                onClick = { onNavigate(dest.route) },
                icon = { Icon(dest.icon, contentDescription = null) },
                label = { Text(dest.label) },
            )
        }
    }
}

@Composable
private fun LabelRayNavigationRail(
    currentRoute: String,
    onNavigate: (String) -> Unit,
) {
    NavigationRail {
        for (dest in LabelRayDestination.entries) {
            NavigationRailItem(
                selected = currentRoute == dest.route,
                onClick = { onNavigate(dest.route) },
                icon = { Icon(dest.icon, contentDescription = null) },
                label = { Text(dest.label) },
            )
        }
    }
}

private fun NavHostController.navigateSingleTop(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
