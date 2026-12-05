package io.appfactory.labelray.ui

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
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
import io.appfactory.labelray.R
import io.appfactory.labelray.data.preferences.UserSettings
import io.appfactory.labelray.domain.model.ScanMode
import io.appfactory.labelray.ui.screens.auth.AuthScreen
import io.appfactory.labelray.ui.screens.compare.CompareScreen
import io.appfactory.labelray.ui.screens.compare.CompareViewModel
import io.appfactory.labelray.ui.screens.plans.SubscriptionScreen
import io.appfactory.labelray.ui.screens.profiles.ProfilesScreen
import io.appfactory.labelray.ui.screens.profiles.ProfilesViewModel
import io.appfactory.labelray.ui.screens.scan.ScanScreen
import io.appfactory.labelray.ui.screens.scan.ScanViewModel
import io.appfactory.labelray.ui.screens.settings.SettingsAction
import io.appfactory.labelray.ui.screens.settings.SettingsScreen
import io.appfactory.labelray.ui.screens.settings.SettingsViewModel
import io.appfactory.labelray.ui.theme.LabelRayTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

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
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val scanViewModel: ScanViewModel = viewModel(factory = ScanViewModel.factory(container))
    val compareViewModel: CompareViewModel = viewModel(factory = CompareViewModel.factory(container))
    val profilesViewModel: ProfilesViewModel = viewModel(factory = ProfilesViewModel.factory(container))
    val settingsViewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.factory(container))
    val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()

    AppSnackbarEffect(
        snackbarHostState = snackbarHostState,
        feedbackMessage = settingsState.localFeedbackMessage,
        currentRoute = currentRoute,
        onClearFeedback = { settingsViewModel.dispatch(SettingsAction.ClearLocalFeedback) },
    )

    HandleIncomingLaunchSignals(
        launchModeSignal = launchModeSignal,
        sharedImageUriSignal = sharedImageUriSignal,
        sharedTextSignal = sharedTextSignal,
        scanViewModel = scanViewModel,
        navController = navController,
        onConsumeLaunchIntent = onConsumeLaunchIntent,
    )

    val useRail = widthSizeClass != WindowWidthSizeClass.Compact
    val showTopLevelNav = LabelRayDestination.entries.any { it.route == currentRoute }

    LabelRayTheme(
        themePreference = settings.themePreference,
        useDynamicColor = settings.useDynamicColor,
    ) {
        LabelRayScaffold(
            navController = navController,
            currentRoute = currentRoute,
            useRail = useRail,
            showTopLevelNav = showTopLevelNav,
            snackbarHostState = snackbarHostState,
            widthSizeClass = widthSizeClass,
            scanViewModel = scanViewModel,
            compareViewModel = compareViewModel,
            profilesViewModel = profilesViewModel,
            settingsViewModel = settingsViewModel,
            onShowSnackbar = { msg -> coroutineScope.launch { snackbarHostState.showSnackbar(msg) } },
            onDismissSnackbar = { snackbarHostState.currentSnackbarData?.dismiss() },
        )
    }
}

@Suppress("LongParameterList")
@Composable
private fun LabelRayScaffold(
    navController: NavHostController,
    currentRoute: String,
    useRail: Boolean,
    showTopLevelNav: Boolean,
    snackbarHostState: SnackbarHostState,
    widthSizeClass: WindowWidthSizeClass,
    scanViewModel: ScanViewModel,
    compareViewModel: CompareViewModel,
    profilesViewModel: ProfilesViewModel,
    settingsViewModel: SettingsViewModel,
    onShowSnackbar: (String) -> Unit,
    onDismissSnackbar: () -> Unit,
) {
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            val hostModifier =
                if (!showTopLevelNav || useRail) {
                    Modifier.navigationBarsPadding().imePadding()
                } else {
                    Modifier
                }
            SnackbarHost(hostState = snackbarHostState, modifier = hostModifier)
        },
        bottomBar = {
            if (!useRail && showTopLevelNav) {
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
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)),
        ) {
            if (useRail && showTopLevelNav) {
                LabelRayNavigationRail(currentRoute) { navController.navigateSingleTop(it) }
            }
            val contentPaneModifier =
                if (useRail && showTopLevelNav) {
                    Modifier.weight(1f).fillMaxSize().navigationBarsPadding()
                } else {
                    Modifier.weight(1f).fillMaxSize()
                }
            Box(modifier = contentPaneModifier) {
                LabelRayNavHost(
                    navController = navController,
                    widthSizeClass = widthSizeClass,
                    scanViewModel = scanViewModel,
                    compareViewModel = compareViewModel,
                    profilesViewModel = profilesViewModel,
                    settingsViewModel = settingsViewModel,
                    onShowSnackbar = onShowSnackbar,
                    onDismissSnackbar = onDismissSnackbar,
                )
            }
        }
    }
}

@Composable
private fun AppSnackbarEffect(
    snackbarHostState: SnackbarHostState,
    feedbackMessage: String?,
    currentRoute: String,
    onClearFeedback: () -> Unit,
) {
    LaunchedEffect(feedbackMessage) {
        if (feedbackMessage != null) {
            snackbarHostState.showSnackbar(feedbackMessage)
            onClearFeedback()
        }
    }

    LaunchedEffect(currentRoute) {
        snackbarHostState.currentSnackbarData?.dismiss()
    }
}

@Composable
private fun LabelRayNavHost(
    navController: NavHostController,
    widthSizeClass: WindowWidthSizeClass,
    scanViewModel: ScanViewModel,
    compareViewModel: CompareViewModel,
    profilesViewModel: ProfilesViewModel,
    settingsViewModel: SettingsViewModel,
    onShowSnackbar: (String) -> Unit,
    onDismissSnackbar: () -> Unit,
) {
    val openPlans: () -> Unit = { navController.navigate(LabelRayRoute.PLANS) { launchSingleTop = true } }
    val openAuth: () -> Unit = { navController.navigate(LabelRayRoute.AUTH) { launchSingleTop = true } }

    NavHost(navController = navController, startDestination = LabelRayDestination.SCAN.route) {
        composable(LabelRayDestination.SCAN.route) {
            ScanScreen(
                viewModel = scanViewModel,
                widthSizeClass = widthSizeClass,
                onNavigateToProfiles = { navController.navigateSingleTop(LabelRayDestination.PROFILES.route) },
                onExploreProPlans = openPlans,
            )
        }
        composable(LabelRayDestination.COMPARE.route) {
            CompareScreen(
                viewModel = compareViewModel,
                onExploreProPlans = openPlans,
            )
        }
        composable(LabelRayDestination.PROFILES.route) {
            ProfilesScreen(
                viewModel = profilesViewModel,
                onExploreProPlans = openPlans,
            )
        }
        composable(LabelRayDestination.SETTINGS.route) {
            SettingsScreen(
                viewModel = settingsViewModel,
                onOpenAuthScreen = openAuth,
                onOpenPlansScreen = openPlans,
                onShowSnackbar = onShowSnackbar,
            )
        }
        composable(LabelRayRoute.AUTH) {
            AuthScreen(
                viewModel = settingsViewModel,
                onContinueOffline = { navController.popBackStack() },
                onAuthCompleted = { navController.popBackStack() },
            )
        }
        composable(LabelRayRoute.PLANS) {
            SubscriptionScreen(
                viewModel = settingsViewModel,
                onBack = {
                    settingsViewModel.dispatch(SettingsAction.ClearLocalFeedback)
                    onDismissSnackbar()
                    navController.popBackStack()
                },
                onShowMessage = onShowSnackbar,
            )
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
                io.appfactory.labelray.ui.screens.scan.ScanAction.AnalyzeCustomText(
                    raw,
                    context.getString(R.string.scan_source_shared_text),
                ),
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
            val selected = currentRoute == dest.route
            NavigationBarItem(
                selected = selected,
                onClick = { onNavigate(dest.route) },
                icon = {
                    Icon(
                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = null,
                    )
                },
                label = { Text(stringResource(dest.labelRes)) },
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
            val selected = currentRoute == dest.route
            NavigationRailItem(
                selected = selected,
                onClick = { onNavigate(dest.route) },
                icon = {
                    Icon(
                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = null,
                    )
                },
                label = { Text(stringResource(dest.labelRes)) },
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
