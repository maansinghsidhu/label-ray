package io.appfactory.labelray.ui.screens.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.labelray.platform.AccountAuthState
import io.appfactory.labelray.platform.AccountProfile
import io.appfactory.labelray.platform.AppTier
import io.appfactory.labelray.platform.AuthProviderMode
import io.appfactory.labelray.platform.DistributionInfo
import io.appfactory.labelray.ui.theme.MonoCodeStyle
import io.appfactory.labelray.ui.theme.ThemePreference

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showPreviewSignInDialog by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize().statusBarsPadding().imePadding().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                "Settings & Tier Preview",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.semantics { heading() },
            )
        }
        item { TierPreviewCard(state.tier, state.isBillingLive, viewModel::toggleProPreview) }
        item {
            AccountAndSyncCard(
                state = state,
                onOpenSignIn = {
                    if (state.authState.providerMode == AuthProviderMode.PLAY_CREDENTIAL_MANAGER_LIVE) {
                        val activity = context.findActivity() ?: context
                        viewModel.signInWithGoogle(activity, "Alex Rivera", "alex.rivera@gmail.com")
                    } else {
                        showPreviewSignInDialog = true
                    }
                },
                onOpenPreviewDialog = { showPreviewSignInDialog = true },
                onSyncProfiles = viewModel::syncProfilesNow,
                onSignOut = viewModel::signOut,
                onClearMessage = viewModel::clearAuthStatus,
            )
        }
        item {
            AppearanceAndBehaviorCard(
                state = state,
                onSelectTheme = viewModel::setThemePreference,
                onToggleDynamic = viewModel::setUseDynamicColor,
                onToggleHaptics = viewModel::setAllergenHaptics,
                onToggleAutoSave = viewModel::setAutoSaveScans,
            )
        }
        item { PrivacyAndDisclaimerCard() }
        item { Spacer(modifier = Modifier.padding(bottom = 16.dp)) }
    }

    if (showPreviewSignInDialog) {
        AccountSignInDialog(
            supportsGoogleSignIn = state.authState.supportsGoogleSignIn,
            onDismiss = { showPreviewSignInDialog = false },
            onConfirm = { name, email ->
                showPreviewSignInDialog = false
                viewModel.signInLocalProfile(name, email.ifBlank { null })
            },
        )
    }
}

@Composable
private fun TierPreviewCard(
    tier: AppTier,
    isBillingLive: Boolean,
    onTogglePro: (Boolean) -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .toggleable(
                        value = tier == AppTier.PRO,
                        role = Role.Switch,
                        onValueChange = onTogglePro,
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null)
                    Column {
                        Text(
                            text = if (tier == AppTier.PRO) "Pro Preview Active" else "Free Tier Active",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "Billing Live: $isBillingLive (1-tap test toggle)",
                            style = MonoCodeStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Switch(
                    checked = tier == AppTier.PRO,
                    onCheckedChange = null,
                    modifier = Modifier.clearAndSetSemantics {},
                )
            }
            HorizontalDivider()
            Text(
                text =
                "Free: Unlimited offline live-camera AR Red/Amber/Green highlights, 4,550+ searchable " +
                    "E100–E1521 & INCI terms, presets, local barcode memory, Share Target, Quick Settings Tile.",
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text =
                "Pro: Multi-field Structured Label Parser (Ingredients, May Contain, Macros), " +
                    "Unlimited Family Sweep Profiles, Chemical Origin Explainer, Shelf A/B Comparison, " +
                    "and Markdown/CSV/PDF Pantry Audit Export.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AccountAndSyncCard(
    state: SettingsUiState,
    onOpenSignIn: () -> Unit,
    onOpenPreviewDialog: () -> Unit,
    onSyncProfiles: () -> Unit,
    onSignOut: () -> Unit,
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Optional Account & Profile Sync", style = MaterialTheme.typography.titleMedium)
                Text(auth.providerMode.badgeLabel, style = MonoCodeStyle, color = MaterialTheme.colorScheme.primary)
            }
            Text(
                text =
                if (auth.supportsGoogleSignIn) {
                    "Optional Google + Firebase Auth profile sync. Instant offline scanning never requires login."
                } else {
                    "100% FOSS build: zero Google Play Services or Firebase SDKs. Optional local vault badge only."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            auth.statusMessage?.let { AuthStatusBanner(it, onClearMessage) }
            if (user == null) {
                SignedOutActionsRow(auth, onOpenSignIn, onOpenPreviewDialog)
            } else {
                SignedInProfileBlock(user, state.profileCount, auth.isSyncing, onSyncProfiles, onSignOut)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SignedOutActionsRow(
    auth: AccountAuthState,
    onOpenSignIn: () -> Unit,
    onOpenPreviewDialog: () -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(onClick = onOpenSignIn, enabled = !auth.isSigningIn, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text =
                if (!auth.supportsGoogleSignIn) {
                    "Create Local Vault Profile"
                } else if (auth.providerMode == AuthProviderMode.PLAY_CREDENTIAL_MANAGER_LIVE) {
                    "Sign in with Google"
                } else {
                    "Sign in with Google (Preview)"
                },
            )
        }
        if (auth.supportsGoogleSignIn && auth.providerMode == AuthProviderMode.PLAY_CREDENTIAL_MANAGER_LIVE) {
            OutlinedButton(onClick = onOpenPreviewDialog, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Preview")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SignedInProfileBlock(
    user: AccountProfile,
    profileCount: Int,
    isSyncing: Boolean,
    onSyncProfiles: () -> Unit,
    onSignOut: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            modifier = Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                user.avatarInitials,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(user.displayName, style = MaterialTheme.typography.titleSmall)
            user.email?.let { Text(it, style = MonoCodeStyle, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            if (user.lastSyncedEpochMs != null) {
                Text(
                    "Synced $profileCount profile(s)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(onClick = onSyncProfiles, enabled = !isSyncing, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Sync Profiles")
        }
        OutlinedButton(onClick = onSignOut, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Sign Out")
        }
    }
}

@Composable
private fun AppearanceAndBehaviorCard(
    state: SettingsUiState,
    onSelectTheme: (ThemePreference) -> Unit,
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
            Text("Appearance & Scanner Feel", style = MaterialTheme.typography.titleMedium)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (pref in ThemePreference.entries) {
                    FilterChip(
                        selected = state.settings.themePreference == pref,
                        onClick = { onSelectTheme(pref) },
                        label = { Text(pref.label) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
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

@Composable
private fun SettingsSwitchRow(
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

@Composable
private fun PrivacyAndDisclaimerCard() {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Outlined.Shield, contentDescription = null)
                Text("Distribution & Medical Disclaimer", style = MaterialTheme.typography.titleMedium)
            }
            Text("Channel: ${DistributionInfo.CHANNEL}", style = MonoCodeStyle)
            Text(
                text =
                "LabelRay runs 100% on-device with zero ads and zero trackers. " +
                    "Ingredient classifications and E-number notes are informational aids only — " +
                    "never a substitute for medical advice. Formulations vary by manufacturer and region; " +
                    "always verify physical product packaging for life-threatening allergies.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AccountSignInDialog(
    supportsGoogleSignIn: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(if (supportsGoogleSignIn) "Alex Rivera" else "FOSS Shopper") }
    var email by rememberSaveable { mutableStateOf(if (supportsGoogleSignIn) "alex.rivera@gmail.com" else "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (supportsGoogleSignIn) "Google Sign-In Preview" else "Local Vault Profile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text =
                    if (supportsGoogleSignIn) {
                        "Sign in with a local Google + Firebase Auth preview profile to test " +
                            "profile sync & sign-out without requiring Play Console OAuth."
                    } else {
                        "Create an offline-only local profile badge for your Pantry Audit exports."
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(if (supportsGoogleSignIn) "Google Email" else "Note / Email (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, email) },
                enabled = name.isNotBlank(),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(if (supportsGoogleSignIn) "Continue with Google" else "Save Profile")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
        },
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
