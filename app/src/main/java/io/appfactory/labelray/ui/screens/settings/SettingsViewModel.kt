package io.appfactory.labelray.ui.screens.settings

import android.content.Context
import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import io.appfactory.labelray.AppContainer
import io.appfactory.labelray.R
import io.appfactory.labelray.data.preferences.LabelRayPreferencesRepository
import io.appfactory.labelray.data.preferences.UserSettings
import io.appfactory.labelray.data.repository.FamilyProfileRepository
import io.appfactory.labelray.data.repository.ScanHistoryRepository
import io.appfactory.labelray.data.repository.clearAllCachedScans
import io.appfactory.labelray.domain.model.ScanMode
import io.appfactory.labelray.platform.AccountAuthRepository
import io.appfactory.labelray.platform.AccountAuthState
import io.appfactory.labelray.platform.AppLocaleManager
import io.appfactory.labelray.platform.AppTier
import io.appfactory.labelray.platform.AuthProviderMode
import io.appfactory.labelray.platform.AuthResult
import io.appfactory.labelray.platform.BillingPlan
import io.appfactory.labelray.platform.DeleteAccountResult
import io.appfactory.labelray.platform.EntitlementRepository
import io.appfactory.labelray.platform.EntitlementSource
import io.appfactory.labelray.platform.ReauthMethod
import io.appfactory.labelray.ui.theme.ThemePreference
import kotlinx.coroutines.CoroutineExceptionHandler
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
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
    private val appContext: Context? = null,
) : ViewModel() {
    private val selectedPlan = MutableStateFlow(restoreSelectedPlan(savedStateHandle))
    private val pendingReauth = MutableStateFlow(restorePendingReauth(savedStateHandle))
    private val localFeedback = MutableStateFlow<String?>(null)
    private val ioErrorHandler =
        CoroutineExceptionHandler { _, _ ->
            localFeedback.value =
                str(
                    R.string.settings_error_save,
                    "Unable to save settings right now. Check available storage.",
                )
        }

    private fun str(
        @StringRes resId: Int,
        fallback: String,
        vararg args: Any,
    ): String = appContext?.let { AppLocaleManager.localizedContext(it).getString(resId, *args) } ?: fallback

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
            initialValue =
            SettingsUiState(
                selectedPlan = selectedPlan.value,
                pendingReauth = pendingReauth.value,
            ),
        )

    fun dispatch(action: SettingsAction) {
        val handled =
            dispatchPlanAction(action) ||
                dispatchPrefAction(action) ||
                dispatchAuthSignInAction(action)
        if (!handled) dispatchSessionAction(action)
    }

    private fun dispatchPlanAction(action: SettingsAction): Boolean {
        when (action) {
            is SettingsAction.ToggleProPreview ->
                viewModelScope.launch {
                    entitlementRepository.setPreviewTier(if (action.enabled) AppTier.PRO else AppTier.FREE)
                    localFeedback.value =
                        if (action.enabled) {
                            str(R.string.settings_banner_pro_enabled, "LabelRay Pro preview enabled.")
                        } else {
                            str(R.string.settings_banner_free_enabled, "Switched to Free tier.")
                        }
                }
            is SettingsAction.SelectPlan -> {
                selectedPlan.value = action.plan
                savedStateHandle[KEY_SELECTED_PLAN] = action.plan.name
            }
            SettingsAction.ActivateSelectedPlan -> {
                val plan = selectedPlan.value
                viewModelScope.launch {
                    entitlementRepository.setPreviewTier(AppTier.PRO)
                    val planTitle = str(plan.titleRes, plan.title)
                    localFeedback.value =
                        str(
                            R.string.settings_banner_plan_active,
                            "${plan.title} Pro access is now active on this device.",
                            planTitle,
                        )
                }
            }
            SettingsAction.RestorePurchases ->
                viewModelScope.launch {
                    val result = entitlementRepository.restorePurchases()
                    val tier = result.getOrNull()
                    localFeedback.value =
                        when {
                            result.isFailure ->
                                str(
                                    R.string.settings_banner_restore_failed,
                                    "Couldn't check previous purchases right now. Try again shortly.",
                                )
                            tier == AppTier.PRO ->
                                str(R.string.settings_banner_restore_pro, "Pro entitlement restored.")
                            else ->
                                str(
                                    R.string.settings_banner_restore_free,
                                    "No previous Pro purchase found; Free features remain ready.",
                                )
                        }
                }
            else -> return false
        }
        return true
    }

    private fun dispatchPrefAction(action: SettingsAction): Boolean {
        when (action) {
            is SettingsAction.SetThemePreference ->
                viewModelScope.launch(ioErrorHandler) { preferencesRepository.setThemePreference(action.preference) }
            is SettingsAction.SetUseDynamicColor ->
                viewModelScope.launch(ioErrorHandler) { preferencesRepository.setUseDynamicColor(action.enabled) }
            is SettingsAction.SetAllergenHaptics ->
                viewModelScope.launch(ioErrorHandler) { preferencesRepository.setAllergenHaptics(action.enabled) }
            is SettingsAction.SetAutoSaveScans ->
                viewModelScope.launch(ioErrorHandler) { preferencesRepository.setAutoSaveScans(action.enabled) }
            is SettingsAction.SetDefaultScanMode ->
                viewModelScope.launch(ioErrorHandler) { preferencesRepository.setDefaultScanMode(action.mode) }
            SettingsAction.ClearCachedScans ->
                viewModelScope.launch(ioErrorHandler) {
                    scanHistoryRepository.clearAllCachedScans()
                    localFeedback.value =
                        str(R.string.settings_banner_cleared_cache, "Cleared saved scan history cache.")
                }
            SettingsAction.ClearLocalFeedback -> localFeedback.value = null
            else -> return false
        }
        return true
    }

    private fun dispatchAuthSignInAction(action: SettingsAction): Boolean {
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
            else -> return false
        }
        return true
    }

    private fun dispatchSessionAction(action: SettingsAction) {
        when (action) {
            SettingsAction.SyncProfilesNow ->
                viewModelScope.launch {
                    accountAuthRepository.syncProfiles(profileRepository.getProfilesOnce())
                }
            SettingsAction.SignOut ->
                viewModelScope.launch(ioErrorHandler) {
                    updatePendingReauth(null)
                    accountAuthRepository.signOut()
                }
            SettingsAction.RequestDeleteAccount ->
                viewModelScope.launch(ioErrorHandler) { finishDeleteFlow() }
            is SettingsAction.ReauthenticateAndDelete -> handleReauthAndDelete(action.method)
            SettingsAction.DismissReauth -> updatePendingReauth(null)
            SettingsAction.ClearAuthStatus -> accountAuthRepository.clearStatusMessage()
            else -> Unit
        }
    }

    private fun handleReauthAndDelete(method: ReauthMethod) {
        val current = pendingReauth.value ?: return
        updatePendingReauth(current.copy(isWorking = true, errorMessage = null))
        viewModelScope.launch(ioErrorHandler) {
            val reauth = accountAuthRepository.reauthenticate(method)
            if (reauth.isFailure) {
                val fallbackMsg =
                    if (method is ReauthMethod.Google) {
                        str(R.string.settings_error_reauth_google, "Google verification failed.")
                    } else {
                        str(R.string.settings_error_reauth_password, "Password verification failed.")
                    }
                updatePendingReauth(
                    current.copy(
                        isWorking = false,
                        errorMessage = reauth.exceptionOrNull()?.message ?: fallbackMsg,
                    ),
                )
            } else {
                finishDeleteFlow(current)
            }
        }
    }

    private suspend fun finishDeleteFlow(fallbackState: PendingReauthState? = null) {
        when (val res = accountAuthRepository.deleteAccount()) {
            DeleteAccountResult.Success -> {
                updatePendingReauth(null)
                localFeedback.value =
                    str(
                        R.string.settings_banner_account_deleted,
                        "Account deleted. Your on-device scans remain safe.",
                    )
            }
            is DeleteAccountResult.RequiresRecentLogin -> {
                updatePendingReauth(
                    fallbackState?.copy(isWorking = false, errorMessage = res.message)
                        ?: PendingReauthState(res.isGoogleProvider, res.email, res.message),
                )
            }
            is DeleteAccountResult.Failure -> {
                updatePendingReauth(null)
                localFeedback.value = res.message
            }
        }
    }

    private fun updatePendingReauth(next: PendingReauthState?) {
        pendingReauth.value = next
        if (next == null) {
            savedStateHandle[KEY_REAUTH_ACTIVE] = false
            savedStateHandle[KEY_REAUTH_GOOGLE] = null
            savedStateHandle[KEY_REAUTH_EMAIL] = null
            savedStateHandle[KEY_REAUTH_MSG] = null
        } else {
            savedStateHandle[KEY_REAUTH_ACTIVE] = true
            savedStateHandle[KEY_REAUTH_GOOGLE] = next.isGoogleProvider
            savedStateHandle[KEY_REAUTH_EMAIL] = next.email
            savedStateHandle[KEY_REAUTH_MSG] = next.message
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
        private const val KEY_SELECTED_PLAN = "settings_selected_plan"
        private const val KEY_REAUTH_ACTIVE = "settings_reauth_active"
        private const val KEY_REAUTH_GOOGLE = "settings_reauth_google"
        private const val KEY_REAUTH_EMAIL = "settings_reauth_email"
        private const val KEY_REAUTH_MSG = "settings_reauth_msg"

        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(
                modelClass: Class<T>,
                extras: CreationExtras,
            ): T = createInstance(container, extras.createSavedStateHandle()) as T

            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val handle = SavedStateHandle()
                return createInstance(container, handle) as T
            }
        }

        private fun createInstance(
            container: AppContainer,
            savedStateHandle: SavedStateHandle,
        ): SettingsViewModel = SettingsViewModel(
            preferencesRepository = container.preferencesRepository,
            entitlementRepository = container.entitlementRepository,
            accountAuthRepository = container.accountAuthRepository,
            profileRepository = container.profileRepository,
            scanHistoryRepository = container.scanHistoryRepository,
            savedStateHandle = savedStateHandle,
            appContext = container.applicationContext,
        )

        private fun restoreSelectedPlan(handle: SavedStateHandle): BillingPlan {
            val raw = handle.get<String>(KEY_SELECTED_PLAN) ?: return BillingPlan.YEARLY
            return runCatching { BillingPlan.valueOf(raw) }.getOrDefault(BillingPlan.YEARLY)
        }

        private fun restorePendingReauth(handle: SavedStateHandle): PendingReauthState? {
            val active = handle.get<Boolean>(KEY_REAUTH_ACTIVE) == true
            val message = handle.get<String>(KEY_REAUTH_MSG)
            return if (active && message != null) {
                PendingReauthState(
                    isGoogleProvider = handle.get<Boolean>(KEY_REAUTH_GOOGLE) ?: false,
                    email = handle.get<String>(KEY_REAUTH_EMAIL),
                    message = message,
                )
            } else {
                null
            }
        }
    }
}
