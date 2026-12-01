package io.appfactory.labelray.ui.screens.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.appfactory.labelray.AppContainer
import io.appfactory.labelray.data.preferences.LabelRayPreferencesRepository
import io.appfactory.labelray.data.preferences.UserSettings
import io.appfactory.labelray.data.repository.FamilyProfileRepository
import io.appfactory.labelray.data.repository.ScanHistoryRepository
import io.appfactory.labelray.domain.model.ScanMode
import io.appfactory.labelray.platform.AccountAuthRepository
import io.appfactory.labelray.platform.AccountAuthState
import io.appfactory.labelray.platform.AppTier
import io.appfactory.labelray.platform.AuthProviderMode
import io.appfactory.labelray.platform.AuthResult
import io.appfactory.labelray.platform.BillingPlan
import io.appfactory.labelray.platform.DeleteAccountResult
import io.appfactory.labelray.platform.EntitlementRepository
import io.appfactory.labelray.platform.EntitlementSource
import io.appfactory.labelray.platform.ReauthMethod
import io.appfactory.labelray.ui.theme.ThemePreference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PendingReauthState(
    val isGoogleProvider: Boolean,
    val email: String?,
    val message: String,
    val isWorking: Boolean = false,
    val errorMessage: String? = null,
)

data class SettingsUiState(
    val tier: AppTier = AppTier.FREE,
    val entitlementSource: EntitlementSource = EntitlementSource.DEFAULT_FREE,
    val isBillingLive: Boolean = false,
    val settings: UserSettings = UserSettings(),
    val authState: AccountAuthState =
        AccountAuthState(
            providerMode = AuthProviderMode.FOSS_LOCAL_ONLY,
            supportsGoogleSignIn = false,
        ),
    val profileCount: Int = 1,
    val savedScanCount: Int = 0,
    val selectedPlan: BillingPlan = BillingPlan.YEARLY,
    val pendingReauth: PendingReauthState? = null,
    val localFeedbackMessage: String? = null,
)

sealed interface SettingsAction {
    data class ToggleProPreview(val enabled: Boolean) : SettingsAction

    data class SelectPlan(val plan: BillingPlan) : SettingsAction

    data object ActivateSelectedPlan : SettingsAction

    data object RestorePurchases : SettingsAction

    data class SetThemePreference(val preference: ThemePreference) : SettingsAction

    data class SetUseDynamicColor(val enabled: Boolean) : SettingsAction

    data class SetAllergenHaptics(val enabled: Boolean) : SettingsAction

    data class SetAutoSaveScans(val enabled: Boolean) : SettingsAction

    data class SetDefaultScanMode(val mode: ScanMode) : SettingsAction

    data class SignInWithGoogle(
        val activityContext: Context,
        val previewName: String = "Alex Rivera",
        val previewEmail: String = "alex.rivera@gmail.com",
        val onSuccess: () -> Unit = {},
    ) : SettingsAction

    data class SignInWithEmail(
        val email: String,
        val password: String,
        val onSuccess: () -> Unit = {},
    ) : SettingsAction

    data class CreateAccountWithEmail(
        val displayName: String,
        val email: String,
        val password: String,
        val onSuccess: () -> Unit = {},
    ) : SettingsAction

    data class SendPasswordReset(val email: String) : SettingsAction

    data class SignInLocalProfile(
        val displayName: String,
        val email: String?,
        val onSuccess: () -> Unit = {},
    ) : SettingsAction

    data object SyncProfilesNow : SettingsAction

    data object SignOut : SettingsAction

    data object RequestDeleteAccount : SettingsAction

    data class ReauthenticateAndDelete(val method: ReauthMethod) : SettingsAction

    data object DismissReauth : SettingsAction

    data object ClearCachedScans : SettingsAction

    data object ClearAuthStatus : SettingsAction

    data object ClearLocalFeedback : SettingsAction
}

class SettingsViewModel(
    private val preferencesRepository: LabelRayPreferencesRepository,
    private val entitlementRepository: EntitlementRepository,
    private val accountAuthRepository: AccountAuthRepository,
    private val profileRepository: FamilyProfileRepository,
    private val scanHistoryRepository: ScanHistoryRepository,
) : ViewModel() {
    private val selectedPlan = MutableStateFlow(BillingPlan.YEARLY)
    private val pendingReauth = MutableStateFlow<PendingReauthState?>(null)
    private val localFeedback = MutableStateFlow<String?>(null)

    private val repoCombo =
        combine(
            entitlementRepository.tier,
            entitlementRepository.source,
            preferencesRepository.settings,
            accountAuthRepository.state,
            profileRepository.observeProfiles(),
        ) { tier, source, settings, auth, profiles ->
            BaseSettingsState(tier, source, settings, auth, profiles.size)
        }

    val uiState: StateFlow<SettingsUiState> =
        combine(
            repoCombo,
            scanHistoryRepository.observeSavedScans(),
            selectedPlan,
            pendingReauth,
            localFeedback,
        ) { base, scans, plan, reauth, feedback ->
            SettingsUiState(
                tier = base.tier,
                entitlementSource = base.source,
                isBillingLive = entitlementRepository.isBillingLive,
                settings = base.settings,
                authState = base.auth,
                profileCount = base.profileCount,
                savedScanCount = scans.size,
                selectedPlan = plan,
                pendingReauth = reauth,
                localFeedbackMessage = feedback,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SettingsUiState(),
        )

    fun dispatch(action: SettingsAction) {
        when (action) {
            is SettingsAction.ToggleProPreview,
            is SettingsAction.SelectPlan,
            SettingsAction.ActivateSelectedPlan,
            SettingsAction.RestorePurchases,
            is SettingsAction.SetThemePreference,
            is SettingsAction.SetUseDynamicColor,
            is SettingsAction.SetAllergenHaptics,
            is SettingsAction.SetAutoSaveScans,
            is SettingsAction.SetDefaultScanMode,
            SettingsAction.ClearCachedScans,
            SettingsAction.ClearLocalFeedback,
            -> dispatchSettingsAndPlans(action)
            else -> dispatchAccountAction(action)
        }
    }

    private fun dispatchSettingsAndPlans(action: SettingsAction) {
        when (action) {
            is SettingsAction.ToggleProPreview ->
                viewModelScope.launch {
                    entitlementRepository.setPreviewTier(if (action.enabled) AppTier.PRO else AppTier.FREE)
                    localFeedback.value =
                        if (action.enabled) "LabelRay Pro preview enabled." else "Switched to Free tier."
                }
            is SettingsAction.SelectPlan -> selectedPlan.value = action.plan
            SettingsAction.ActivateSelectedPlan -> {
                val plan = selectedPlan.value
                viewModelScope.launch {
                    entitlementRepository.setPreviewTier(AppTier.PRO)
                    localFeedback.value = "${plan.title} Pro access is now active on this device."
                }
            }
            SettingsAction.RestorePurchases ->
                viewModelScope.launch {
                    val result = entitlementRepository.restorePurchases()
                    val tier = result.getOrNull()
                    localFeedback.value =
                        when {
                            result.isFailure -> "Couldn't check previous purchases right now. Try again shortly."
                            tier == AppTier.PRO -> "Pro entitlement restored."
                            else -> "No previous Pro purchase found; Free features remain ready."
                        }
                }
            is SettingsAction.SetThemePreference ->
                viewModelScope.launch { preferencesRepository.setThemePreference(action.preference) }
            is SettingsAction.SetUseDynamicColor ->
                viewModelScope.launch { preferencesRepository.setUseDynamicColor(action.enabled) }
            is SettingsAction.SetAllergenHaptics ->
                viewModelScope.launch { preferencesRepository.setAllergenHaptics(action.enabled) }
            is SettingsAction.SetAutoSaveScans ->
                viewModelScope.launch { preferencesRepository.setAutoSaveScans(action.enabled) }
            is SettingsAction.SetDefaultScanMode ->
                viewModelScope.launch { preferencesRepository.setDefaultScanMode(action.mode) }
            SettingsAction.ClearCachedScans ->
                viewModelScope.launch {
                    scanHistoryRepository.clearAllCachedScans()
                    localFeedback.value = "Cleared saved scan history cache."
                }
            SettingsAction.ClearLocalFeedback -> localFeedback.value = null
            else -> Unit
        }
    }

    private fun dispatchAccountAction(action: SettingsAction) {
        when (action) {
            is SettingsAction.SignInWithGoogle ->
                viewModelScope.launch {
                    val result =
                        accountAuthRepository.signInWithGoogle(
                            activityContext = action.activityContext,
                            previewName = action.previewName,
                            previewEmail = action.previewEmail,
                        )
                    if (result is AuthResult.Success) action.onSuccess()
                }
            is SettingsAction.SignInWithEmail ->
                viewModelScope.launch {
                    if (accountAuthRepository.signInWithEmail(action.email, action.password) is AuthResult.Success) {
                        action.onSuccess()
                    }
                }
            is SettingsAction.CreateAccountWithEmail ->
                viewModelScope.launch {
                    val res =
                        accountAuthRepository.createAccountWithEmail(
                            displayName = action.displayName,
                            email = action.email,
                            password = action.password,
                        )
                    if (res is AuthResult.Success) action.onSuccess()
                }
            is SettingsAction.SendPasswordReset ->
                viewModelScope.launch { accountAuthRepository.sendPasswordReset(action.email) }
            is SettingsAction.SignInLocalProfile ->
                viewModelScope.launch {
                    val res = accountAuthRepository.signInLocalProfile(action.displayName, action.email)
                    if (res is AuthResult.Success) action.onSuccess()
                }
            SettingsAction.SyncProfilesNow ->
                viewModelScope.launch {
                    accountAuthRepository.syncProfiles(profileRepository.getProfilesOnce())
                }
            SettingsAction.SignOut ->
                viewModelScope.launch {
                    pendingReauth.value = null
                    accountAuthRepository.signOut()
                }
            SettingsAction.RequestDeleteAccount ->
                viewModelScope.launch { finishDeleteFlow() }
            is SettingsAction.ReauthenticateAndDelete -> handleReauthAndDelete(action.method)
            SettingsAction.DismissReauth -> pendingReauth.value = null
            SettingsAction.ClearAuthStatus -> accountAuthRepository.clearStatusMessage()
            else -> Unit
        }
    }

    private fun handleReauthAndDelete(method: ReauthMethod) {
        val current = pendingReauth.value ?: return
        pendingReauth.value = current.copy(isWorking = true, errorMessage = null)
        viewModelScope.launch {
            val reauth = accountAuthRepository.reauthenticate(method)
            if (reauth.isFailure) {
                val fallbackMsg =
                    if (method is ReauthMethod.Google) {
                        "Google verification failed."
                    } else {
                        "Password verification failed."
                    }
                pendingReauth.value =
                    current.copy(
                        isWorking = false,
                        errorMessage = reauth.exceptionOrNull()?.message ?: fallbackMsg,
                    )
            } else {
                finishDeleteFlow(current)
            }
        }
    }

    private suspend fun finishDeleteFlow(fallbackState: PendingReauthState? = null) {
        when (val res = accountAuthRepository.deleteAccount()) {
            DeleteAccountResult.Success -> {
                pendingReauth.value = null
                localFeedback.value = "Account deleted. Your on-device scans remain safe."
            }
            is DeleteAccountResult.RequiresRecentLogin -> {
                pendingReauth.value =
                    fallbackState?.copy(isWorking = false, errorMessage = res.message)
                        ?: PendingReauthState(res.isGoogleProvider, res.email, res.message)
            }
            is DeleteAccountResult.Failure -> {
                pendingReauth.value = null
                localFeedback.value = res.message
            }
        }
    }

    fun exportBackupToUri(
        context: Context,
        uri: Uri,
    ) {
        viewModelScope.launch {
            localFeedback.value =
                SettingsBackupCoordinator.exportToUri(context, uri, profileRepository, scanHistoryRepository)
        }
    }

    fun importBackupFromUri(
        context: Context,
        uri: Uri,
    ) {
        viewModelScope.launch {
            localFeedback.value =
                SettingsBackupCoordinator.importFromUri(context, uri, profileRepository, scanHistoryRepository)
        }
    }

    private data class BaseSettingsState(
        val tier: AppTier,
        val source: EntitlementSource,
        val settings: UserSettings,
        val auth: AccountAuthState,
        val profileCount: Int,
    )

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = SettingsViewModel(
                preferencesRepository = container.preferencesRepository,
                entitlementRepository = container.entitlementRepository,
                accountAuthRepository = container.accountAuthRepository,
                profileRepository = container.profileRepository,
                scanHistoryRepository = container.scanHistoryRepository,
            ) as T
        }
    }
}
