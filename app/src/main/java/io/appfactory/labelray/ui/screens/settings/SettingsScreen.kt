package io.appfactory.labelray.ui.screens.settings

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.labelray.BuildConfig
import io.appfactory.labelray.R
import io.appfactory.labelray.platform.AppLocaleManager
import io.appfactory.labelray.platform.AppTier
import io.appfactory.labelray.platform.DistributionInfo
import io.appfactory.labelray.platform.ReauthMethod
import io.appfactory.labelray.ui.theme.MonoCodeStyle

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onOpenAuthScreen: () -> Unit = {},
    onOpenPlansScreen: () -> Unit = {},
    onShowSnackbar: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showLogoutConfirm by rememberSaveable { mutableStateOf(false) }
    var deleteAccountStep by rememberSaveable { mutableIntStateOf(0) }
    var showClearCacheConfirm by rememberSaveable { mutableStateOf(false) }
    var showPrivacyDialog by rememberSaveable { mutableStateOf(false) }
    var showTermsDialog by rememberSaveable { mutableStateOf(false) }
    var showLicensesDialog by rememberSaveable { mutableStateOf(false) }
    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }
    var developerExpanded by rememberSaveable { mutableStateOf(false) }

    val exportLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            if (uri != null) viewModel.exportBackupToUri(context, uri)
        }
    val importLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) viewModel.importBackupFromUri(context, uri)
        }

    SettingsContentList(
        state = state,
        developerExpanded = developerExpanded,
        onAction = viewModel::dispatch,
        onOpenAuthScreen = onOpenAuthScreen,
        onOpenPlansScreen = onOpenPlansScreen,
        onToggleDeveloper = { developerExpanded = !developerExpanded },
        onRequestLogout = { showLogoutConfirm = true },
        onRequestDeleteAccount = { deleteAccountStep = 1 },
        onOpenLanguagePicker = { showLanguageDialog = true },
        onExportJson = {
            try {
                exportLauncher.launch("labelray-backup.json")
            } catch (_: ActivityNotFoundException) {
                onShowSnackbar(context.getString(R.string.settings_error_no_doc_saver))
            }
        },
        onImportJson = {
            try {
                importLauncher.launch(arrayOf("application/json", "text/*"))
            } catch (_: ActivityNotFoundException) {
                onShowSnackbar(context.getString(R.string.settings_error_no_file_picker))
            }
        },
        onRequestClearCache = { showClearCacheConfirm = true },
        onOpenPrivacy = { showPrivacyDialog = true },
        onOpenTerms = { showTermsDialog = true },
        onOpenLicenses = { showLicensesDialog = true },
        onShowSnackbar = onShowSnackbar,
        modifier = modifier,
    )

    SettingsDialogsHost(
        showLogoutConfirm = showLogoutConfirm,
        deleteAccountStep = deleteAccountStep,
        showClearCacheConfirm = showClearCacheConfirm,
        showPrivacyDialog = showPrivacyDialog,
        showTermsDialog = showTermsDialog,
        showLicensesDialog = showLicensesDialog,
        showLanguageDialog = showLanguageDialog,
        state = state,
        viewModel = viewModel,
        onDismissLogout = { showLogoutConfirm = false },
        onSetDeleteStep = { deleteAccountStep = it },
        onDismissClearCache = { showClearCacheConfirm = false },
        onDismissPrivacy = { showPrivacyDialog = false },
        onDismissTerms = { showTermsDialog = false },
        onDismissLicenses = { showLicensesDialog = false },
        onDismissLanguage = { showLanguageDialog = false },
    )
}

@Composable
private fun SettingsContentList(
    state: SettingsUiState,
    developerExpanded: Boolean,
    onAction: (SettingsAction) -> Unit,
    onOpenAuthScreen: () -> Unit,
    onOpenPlansScreen: () -> Unit,
    onToggleDeveloper: () -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
    onOpenLanguagePicker: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onRequestClearCache: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenLicenses: () -> Unit,
    onShowSnackbar: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize().statusBarsPadding().imePadding().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.semantics { heading() },
            )
        }
        item {
            AccountAndSyncCard(
                state = state,
                onOpenAuthScreen = onOpenAuthScreen,
                onSyncProfiles = { onAction(SettingsAction.SyncProfilesNow) },
                onRequestLogout = onRequestLogout,
                onRequestDeleteAccount = onRequestDeleteAccount,
                onClearMessage = { onAction(SettingsAction.ClearAuthStatus) },
            )
        }
        item { SubscriptionSummaryCard(tier = state.tier, onManagePlans = onOpenPlansScreen) }
        item {
            PreferencesSectionCard(
                state = state,
                onSelectTheme = { onAction(SettingsAction.SetThemePreference(it)) },
                onSelectDefaultMode = { onAction(SettingsAction.SetDefaultScanMode(it)) },
                onToggleDynamic = { onAction(SettingsAction.SetUseDynamicColor(it)) },
                onToggleHaptics = { onAction(SettingsAction.SetAllergenHaptics(it)) },
                onToggleAutoSave = { onAction(SettingsAction.SetAutoSaveScans(it)) },
            )
        }
        item { LanguageSectionCard(onOpenLanguagePicker = onOpenLanguagePicker) }
        item {
            DataAndPrivacySectionCard(
                savedScanCount = state.savedScanCount,
                onExportJson = onExportJson,
                onImportJson = onImportJson,
                onRequestClearCache = onRequestClearCache,
                onOpenPrivacy = onOpenPrivacy,
                onOpenTerms = onOpenTerms,
            )
        }
        item { SettingsAboutGrowthItem(onOpenLicenses = onOpenLicenses, onShowSnackbar = onShowSnackbar) }
        if (BuildConfig.DEBUG || BuildConfig.FLAVOR == "foss") {
            item {
                DeveloperPreviewSectionCard(
                    expanded = developerExpanded,
                    tier = state.tier,
                    isBillingLive = state.isBillingLive,
                    onToggleExpanded = onToggleDeveloper,
                    onToggleProPreview = { onAction(SettingsAction.ToggleProPreview(it)) },
                )
            }
        }
        item { Spacer(modifier = Modifier.padding(bottom = 16.dp)) }
    }
}

@Composable
private fun SettingsAboutGrowthItem(
    onOpenLicenses: () -> Unit,
    onShowSnackbar: (String) -> Unit,
) {
    val context = LocalContext.current
    AboutAndGrowthSectionCard(
        onRateApp = {
            if (!SettingsExternalActions.openRateApp(context)) {
                onShowSnackbar(context.getString(R.string.settings_error_no_store_browser))
            }
        },
        onShareApp = {
            if (!SettingsExternalActions.shareApp(context)) {
                onShowSnackbar(context.getString(R.string.settings_error_no_share_handler))
            }
        },
        onSendFeedback = {
            if (!SettingsExternalActions.sendFeedback(context)) {
                onShowSnackbar(context.getString(R.string.settings_error_no_email_app))
            }
        },
        onOpenLicenses = onOpenLicenses,
    )
}

@Composable
private fun DeveloperPreviewSectionCard(
    expanded: Boolean,
    tier: AppTier,
    isBillingLive: Boolean,
    onToggleExpanded: () -> Unit,
    onToggleProPreview: (Boolean) -> Unit,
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
                    .clickable(onClick = onToggleExpanded),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.settings_dev_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription =
                    stringResource(
                        if (expanded) R.string.settings_dev_cd_collapse else R.string.settings_dev_cd_expand,
                    ),
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_dev_preview_title),
                        subtitle = stringResource(R.string.settings_dev_preview_subtitle),
                        checked = tier == AppTier.PRO,
                        onCheckedChange = onToggleProPreview,
                    )
                    Text(
                        text =
                        stringResource(
                            R.string.settings_dev_channel_format,
                            DistributionInfo.CHANNEL,
                            isBillingLive.toString(),
                            tier.name,
                        ),
                        style = MonoCodeStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsDialogsHost(
    showLogoutConfirm: Boolean,
    deleteAccountStep: Int,
    showClearCacheConfirm: Boolean,
    showPrivacyDialog: Boolean,
    showTermsDialog: Boolean,
    showLicensesDialog: Boolean,
    showLanguageDialog: Boolean,
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    onDismissLogout: () -> Unit,
    onSetDeleteStep: (Int) -> Unit,
    onDismissClearCache: () -> Unit,
    onDismissPrivacy: () -> Unit,
    onDismissTerms: () -> Unit,
    onDismissLicenses: () -> Unit,
    onDismissLanguage: () -> Unit,
) {
    val context = LocalContext.current
    if (showLogoutConfirm) {
        LogoutConfirmationDialog(
            onConfirmLogout = {
                onDismissLogout()
                viewModel.dispatch(SettingsAction.SignOut)
            },
            onDismiss = onDismissLogout,
        )
    }
    if (deleteAccountStep > 0) {
        DeleteAccountStepDialog(
            step = deleteAccountStep,
            isDeleting = state.authState.isDeletingAccount,
            onAdvanceToFinalConfirm = { onSetDeleteStep(2) },
            onConfirmPermanentDelete = {
                onSetDeleteStep(0)
                viewModel.dispatch(SettingsAction.RequestDeleteAccount)
            },
            onDismiss = { onSetDeleteStep(0) },
        )
    }
    state.pendingReauth?.let { reauth ->
        ReauthBeforeDeleteDialog(
            reauth = reauth,
            onReauthGoogle = {
                viewModel.dispatch(SettingsAction.ReauthenticateAndDelete(ReauthMethod.Google(context)))
            },
            onReauthPassword = { password ->
                viewModel.dispatch(SettingsAction.ReauthenticateAndDelete(ReauthMethod.Password(password)))
            },
            onDismiss = { viewModel.dispatch(SettingsAction.DismissReauth) },
        )
    }
    if (showClearCacheConfirm) {
        ClearCacheConfirmDialog(
            savedScanCount = state.savedScanCount,
            onConfirmClear = {
                onDismissClearCache()
                viewModel.dispatch(SettingsAction.ClearCachedScans)
            },
            onDismiss = onDismissClearCache,
        )
    }
    if (showPrivacyDialog) PrivacyPolicyDialog(onDismiss = onDismissPrivacy)
    if (showTermsDialog) TermsOfServiceDialog(onDismiss = onDismissTerms)
    if (showLicensesDialog) OpenSourceLicensesDialog(onDismiss = onDismissLicenses)
    if (showLanguageDialog) LanguagePickerDialog(onDismiss = onDismissLanguage)
}

@Composable
private fun LanguagePickerDialog(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val currentTag = AppLocaleManager.getSelectedLocaleTag(context)
    val options =
        listOf(AppLocaleManager.SYSTEM_DEFAULT_TAG to stringResource(R.string.language_system_default)) +
            AppLocaleManager.supportedLocales.map { it.languageTag to it.nativeName }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_language_dialog_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                for ((tag, label) in options) {
                    val selected = currentTag.equals(tag, ignoreCase = true)
                    Row(
                        modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(
                                selected = selected,
                                role = Role.RadioButton,
                                onClick = {
                                    onDismiss()
                                    context.findActivity()?.let { activity ->
                                        AppLocaleManager.setApplicationLocale(activity, tag)
                                    }
                                },
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selected, onClick = null)
                        Spacer(Modifier.width(8.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun ClearCacheConfirmDialog(
    savedScanCount: Int,
    onConfirmClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_clear_cache_title)) },
        text = {
            Text(
                stringResource(R.string.settings_clear_cache_body, savedScanCount),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmClear,
                colors =
                ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.settings_clear_cache_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
