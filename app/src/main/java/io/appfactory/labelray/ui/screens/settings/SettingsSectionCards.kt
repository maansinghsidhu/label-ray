package io.appfactory.labelray.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Feedback
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.labelray.BuildConfig
import io.appfactory.labelray.domain.model.ScanMode
import io.appfactory.labelray.platform.AccountAuthState
import io.appfactory.labelray.platform.AccountProfile
import io.appfactory.labelray.platform.AppTier
import io.appfactory.labelray.platform.DistributionInfo
import io.appfactory.labelray.ui.theme.MonoCodeStyle
import io.appfactory.labelray.ui.theme.ThemePreference
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val SyncTimestampFormatter =
    DateTimeFormatter.ofPattern("MMM d, HH:mm").withZone(ZoneId.systemDefault())

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AccountAndSyncCard(
    state: SettingsUiState,
    onOpenAuthScreen: () -> Unit,
    onSyncProfiles: () -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
    onClearMessage: () -> Unit,
) {
    val auth = state.authState
    val user = auth.currentUser

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = if (auth.supportsGoogleSignIn) "Account & Cloud Sync" else "On-Device Vault Profile",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                )
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.extraSmall,
                ) {
                    Text(
                        text = auth.providerMode.badgeLabel,
                        style = MonoCodeStyle,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            Text(
                text =
                if (auth.supportsGoogleSignIn) {
                    "Sign in optionally with Google or Email to back up family dietary profiles. " +
                        "Live label scanning always works offline."
                } else {
                    "100% offline open-source build. Profiles and scans stay privately in on-device storage."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            auth.statusMessage?.let { AuthStatusBanner(it, onClearMessage) }
            if (user == null) {
                SignedOutAccountActions(auth = auth, onOpenAuthScreen = onOpenAuthScreen)
            } else {
                SignedInAccountBlock(
                    user = user,
                    auth = auth,
                    profileCount = state.profileCount,
                    onSyncProfiles = onSyncProfiles,
                    onRequestLogout = onRequestLogout,
                    onRequestDeleteAccount = onRequestDeleteAccount,
                )
            }
        }
    }
}

@Composable
private fun AuthStatusBanner(
    message: String,
    onClearMessage: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(message, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            TextButton(onClick = onClearMessage, modifier = Modifier.heightIn(min = 48.dp)) { Text("OK") }
        }
    }
}

@Composable
private fun SignedOutAccountActions(
    auth: AccountAuthState,
    onOpenAuthScreen: () -> Unit,
) {
    Button(
        onClick = onOpenAuthScreen,
        enabled = !auth.isSigningIn,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        Icon(Icons.Outlined.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text = if (auth.supportsGoogleSignIn) "Sign In / Create Account" else "Create Local Vault Profile",
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SignedInAccountBlock(
    user: AccountProfile,
    auth: AccountAuthState,
    profileCount: Int,
    onSyncProfiles: () -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            modifier = Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = user.avatarInitials,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(user.displayName, style = MaterialTheme.typography.titleSmall)
            user.email?.let {
                Text(
                    text = it,
                    style = MonoCodeStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val syncedText =
                user.lastSyncedEpochMs?.let { epoch ->
                    val count = user.lastSyncedProfileCount ?: profileCount
                    val timeLabel = SyncTimestampFormatter.format(Instant.ofEpochMilli(epoch))
                    "Synced $count profile(s) • $timeLabel"
                } ?: "Ready to sync $profileCount profile(s)"
            Text(
                text = syncedText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(
            onClick = onSyncProfiles,
            enabled = !auth.isSyncing && !auth.isDeletingAccount,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Icon(Icons.Outlined.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (auth.isSyncing) "Syncing..." else "Sync Now")
        }
        OutlinedButton(
            onClick = onRequestLogout,
            enabled = !auth.isDeletingAccount,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Log Out")
        }
        if (auth.supportsGoogleSignIn) {
            TextButton(
                onClick = onRequestDeleteAccount,
                enabled = !auth.isDeletingAccount,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Delete Account")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SubscriptionSummaryCard(
    tier: AppTier,
    onManagePlans: () -> Unit,
) {
    val isPro = tier == AppTier.PRO
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Subscription & Plan",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                )
                Surface(
                    color =
                    if (isPro) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    shape = MaterialTheme.shapes.extraSmall,
                ) {
                    Text(
                        text = if (isPro) "PRO" else "FREE",
                        style = MonoCodeStyle,
                        color =
                        if (isPro) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            Text(
                text =
                if (isPro) {
                    "LabelRay Pro is active — Structured Parser, Multi-Member Family Sweep, " +
                        "Shelf A/B Compare, and Audit Exports are unlocked."
                } else {
                    "Unlimited live AR scanning is always free. Compare Pro plans for multi-member " +
                        "family profiles, Shelf A/B compare, and PDF/CSV exports."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FilledTonalButton(
                onClick = onManagePlans,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (isPro) "Manage Plan & Billing" else "Compare Plans & Upgrade")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PreferencesSectionCard(
    state: SettingsUiState,
    onSelectTheme: (ThemePreference) -> Unit,
    onSelectDefaultMode: (ScanMode) -> Unit,
    onToggleDynamic: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleAutoSave: (Boolean) -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "App Preferences",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            Text("Theme", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                for (pref in ThemePreference.entries) {
                    FilterChip(
                        selected = state.settings.themePreference == pref,
                        onClick = { onSelectTheme(pref) },
                        label = { Text(pref.label) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
            Text("Default Scan Mode", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = state.settings.defaultScanMode == ScanMode.FOOD,
                    onClick = { onSelectDefaultMode(ScanMode.FOOD) },
                    label = { Text("Food Labels") },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
                FilterChip(
                    selected = state.settings.defaultScanMode == ScanMode.COSMETIC_INCI,
                    onClick = { onSelectDefaultMode(ScanMode.COSMETIC_INCI) },
                    label = { Text("Cosmetic INCI") },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
            HorizontalDivider()
            SettingsSwitchRow(
                title = "Material You Chrome",
                subtitle = "Uses wallpaper tint for buttons; Red/Amber/Emerald AR boxes stay calibrated.",
                checked = state.settings.useDynamicColor,
                onCheckedChange = onToggleDynamic,
            )
            SettingsSwitchRow(
                title = "Allergen Lock Haptics",
                subtitle = "Tactile detent feedback when a live scan locks onto an Avoid trigger.",
                checked = state.settings.allergenHapticsEnabled,
                onCheckedChange = onToggleHaptics,
            )
            SettingsSwitchRow(
                title = "Auto-Save History",
                subtitle = "Keep a local offline record when scanning barcodes.",
                checked = state.settings.autoSaveScans,
                onCheckedChange = onToggleAutoSave,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DataAndPrivacySectionCard(
    savedScanCount: Int,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onRequestClearCache: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = "Data & Privacy",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(onClick = onExportJson, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export JSON")
                }
                OutlinedButton(onClick = onImportJson, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Restore JSON")
                }
                OutlinedButton(
                    onClick = onRequestClearCache,
                    enabled = savedScanCount > 0,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Clear Scans ($savedScanCount)")
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                TextButton(onClick = onOpenPrivacy, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.Policy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Privacy Policy")
                }
                TextButton(onClick = onOpenTerms, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Terms of Service")
                }
            }
            Text(
                text =
                "LabelRay runs 100% on-device with zero ads and zero trackers. Ingredient classifications " +
                    "are informational aids only — always verify physical packaging for severe allergies.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AboutAndGrowthSectionCard(
    onRateApp: () -> Unit,
    onShareApp: () -> Unit,
    onSendFeedback: () -> Unit,
    onOpenLicenses: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = "About LabelRay",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(onClick = onRateApp, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.StarOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Rate App")
                }
                OutlinedButton(onClick = onShareApp, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share")
                }
                OutlinedButton(onClick = onSendFeedback, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.Feedback, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Send Feedback")
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Version ${BuildConfig.VERSION_NAME} • ${DistributionInfo.CHANNEL}",
                    style = MonoCodeStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onOpenLicenses, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Open-Source Licenses")
                }
            }
        }
    }
}

@Composable
internal fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier =
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}
