package io.appfactory.labelray.ui

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.ui.graphics.vector.ImageVector
import io.appfactory.labelray.R

enum class LabelRayDestination(
    val route: String,
    val label: String,
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    SCAN(
        route = "scan",
        label = "Scan",
        labelRes = R.string.nav_scan,
        selectedIcon = Icons.Filled.DocumentScanner,
        unselectedIcon = Icons.Outlined.DocumentScanner,
    ),
    COMPARE(
        route = "compare",
        label = "Compare",
        labelRes = R.string.nav_compare,
        selectedIcon = Icons.AutoMirrored.Filled.CompareArrows,
        unselectedIcon = Icons.AutoMirrored.Outlined.CompareArrows,
    ),
    PROFILES(
        route = "profiles",
        label = "Profiles",
        labelRes = R.string.nav_profiles,
        selectedIcon = Icons.Filled.ManageAccounts,
        unselectedIcon = Icons.Outlined.ManageAccounts,
    ),
    SETTINGS(
        route = "settings",
        label = "Settings",
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Filled.Tune,
        unselectedIcon = Icons.Outlined.Tune,
    ),
}

object LabelRayRoute {
    const val AUTH = "auth"
    const val PLANS = "plans"
}
