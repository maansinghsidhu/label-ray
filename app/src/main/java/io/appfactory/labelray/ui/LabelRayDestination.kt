package io.appfactory.labelray.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.ui.graphics.vector.ImageVector

enum class LabelRayDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    SCAN("scan", "Scan", Icons.Outlined.DocumentScanner),
    COMPARE("compare", "Compare", Icons.AutoMirrored.Outlined.CompareArrows),
    PROFILES("profiles", "Profiles", Icons.Outlined.ManageAccounts),
    SETTINGS("settings", "Settings", Icons.Outlined.Tune),
}
