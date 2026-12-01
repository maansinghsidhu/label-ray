package io.appfactory.labelray.ui.screens.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.appfactory.labelray.AppContainer
import io.appfactory.labelray.data.preferences.LabelRayPreferencesRepository
import io.appfactory.labelray.data.preferences.UserSettings
import io.appfactory.labelray.data.repository.FamilyProfileRepository
import io.appfactory.labelray.platform.AccountAuthRepository
import io.appfactory.labelray.platform.AccountAuthState
import io.appfactory.labelray.platform.AppTier
import io.appfactory.labelray.platform.AuthProviderMode
import io.appfactory.labelray.platform.EntitlementRepository
import io.appfactory.labelray.platform.EntitlementSource
import io.appfactory.labelray.ui.theme.ThemePreference
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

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
)

class SettingsViewModel(
    private val preferencesRepository: LabelRayPreferencesRepository,
    private val entitlementRepository: EntitlementRepository,
    private val accountAuthRepository: AccountAuthRepository,
    private val profileRepository: FamilyProfileRepository,
) : ViewModel() {
    val uiState: StateFlow<SettingsUiState> =
        combine(
            entitlementRepository.tier,
            entitlementRepository.source,
            preferencesRepository.settings,
            accountAuthRepository.state,
            profileRepository.observeProfiles(),
        ) { tier, source, settings, auth, profiles ->
            SettingsUiState(
                tier = tier,
                entitlementSource = source,
                isBillingLive = entitlementRepository.isBillingLive,
                settings = settings,
                authState = auth,
                profileCount = profiles.size,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SettingsUiState(),
        )

    fun toggleProPreview(enablePro: Boolean) {
        viewModelScope.launch {
            entitlementRepository.setPreviewTier(if (enablePro) AppTier.PRO else AppTier.FREE)
        }
    }

    fun setThemePreference(preference: ThemePreference) {
        viewModelScope.launch { preferencesRepository.setThemePreference(preference) }
    }

    fun setUseDynamicColor(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setUseDynamicColor(enabled) }
    }

    fun setAllergenHaptics(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAllergenHaptics(enabled) }
    }

    fun setAutoSaveScans(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAutoSaveScans(enabled) }
    }

    fun signInWithGoogle(
        activityContext: Context,
        previewName: String,
        previewEmail: String,
    ) {
        viewModelScope.launch {
            accountAuthRepository.signInWithGoogle(activityContext, previewName, previewEmail)
        }
    }

    fun signInLocalProfile(
        displayName: String,
        email: String?,
    ) {
        viewModelScope.launch {
            accountAuthRepository.signInLocalProfile(displayName, email)
        }
    }

    fun syncProfilesNow() {
        viewModelScope.launch {
            val profiles = profileRepository.getProfilesOnce()
            accountAuthRepository.syncProfiles(profiles)
        }
    }

    fun signOut() {
        viewModelScope.launch {
            accountAuthRepository.signOut()
        }
    }

    fun clearAuthStatus() {
        accountAuthRepository.clearStatusMessage()
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = SettingsViewModel(
                preferencesRepository = container.preferencesRepository,
                entitlementRepository = container.entitlementRepository,
                accountAuthRepository = container.accountAuthRepository,
                profileRepository = container.profileRepository,
            ) as T
        }
    }
}
