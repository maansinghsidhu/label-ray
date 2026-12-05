package io.appfactory.labelray.ui.screens.profiles

import android.content.Context
import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import io.appfactory.labelray.AppContainer
import io.appfactory.labelray.R
import io.appfactory.labelray.data.catalog.IngredientCatalogRepository
import io.appfactory.labelray.data.preferences.LabelRayPreferencesRepository
import io.appfactory.labelray.data.preferences.UserSettings
import io.appfactory.labelray.data.repository.FamilyProfileRepository
import io.appfactory.labelray.domain.model.DietaryPreset
import io.appfactory.labelray.domain.model.FamilyMemberProfile
import io.appfactory.labelray.domain.model.IngredientEntry
import io.appfactory.labelray.platform.AppLocaleManager
import io.appfactory.labelray.platform.AppTier
import io.appfactory.labelray.platform.EntitlementRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ProfilesSubTab(
    val label: String,
    @StringRes val labelRes: Int,
) {
    PROFILES("Dietary Profiles", R.string.profiles_tab_dietary),
    GLOSSARY("E-Numbers & INCI", R.string.profiles_tab_glossary),
}

enum class GlossaryFilter(
    val id: String,
    val label: String,
    @StringRes val labelRes: Int,
) {
    ALL("ALL", "All", R.string.glossary_filter_all),
    E_NUMBERS("E_NUMBERS", "E-Numbers", R.string.glossary_filter_e_numbers),
    ALLERGENS("ALLERGENS", "Allergens", R.string.glossary_filter_allergens),
    COSMETIC("COSMETIC", "Cosmetic INCI", R.string.glossary_filter_cosmetic),
    AMBIGUOUS("AMBIGUOUS", "Ambiguous", R.string.glossary_filter_ambiguous),
}

sealed interface ProfilesAction {
    data class SelectSubTab(val tab: ProfilesSubTab) : ProfilesAction

    data class SelectProfile(val profileId: Long) : ProfilesAction

    data class TogglePreset(val profileId: Long, val preset: DietaryPreset) : ProfilesAction

    data class AddCustomAvoid(val profileId: Long, val term: String) : ProfilesAction

    data class RemoveCustomAvoid(val profileId: Long, val term: String) : ProfilesAction

    data class AddFamilyMember(
        val name: String,
        val presets: Set<DietaryPreset>,
        val customAvoidTerms: List<String>,
    ) : ProfilesAction

    data class ToggleMemberActive(val profileId: Long) : ProfilesAction

    data class DeleteMember(val profileId: Long) : ProfilesAction

    data class SetFamilySweep(val enabled: Boolean) : ProfilesAction

    data object UnlockProPreview : ProfilesAction

    data class UpdateGlossaryQuery(val query: String) : ProfilesAction

    data class SelectGlossaryFilter(val filter: GlossaryFilter) : ProfilesAction

    data class SelectGlossaryEntry(val entry: IngredientEntry?) : ProfilesAction

    data object ClearStatusMessage : ProfilesAction
}

data class ProfilesUiState(
    val subTab: ProfilesSubTab = ProfilesSubTab.PROFILES,
    val tier: AppTier = AppTier.FREE,
    val isBillingLive: Boolean = false,
    val profiles: List<FamilyMemberProfile> = emptyList(),
    val selectedProfileId: Long = 1L,
    val familySweepEnabled: Boolean = false,
    val glossaryQuery: String = "",
    val glossaryFilter: GlossaryFilter = GlossaryFilter.ALL,
    val glossaryResults: List<IngredientEntry> = emptyList(),
    val totalIndexedTermsCount: Int = 0,
    val selectedGlossaryEntry: IngredientEntry? = null,
    val statusMessage: String? = null,
)

class ProfilesViewModel(
    private val catalogRepository: IngredientCatalogRepository,
    private val profileRepository: FamilyProfileRepository,
    private val preferencesRepository: LabelRayPreferencesRepository,
    private val entitlementRepository: EntitlementRepository,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
    private val appContext: Context? = null,
) : ViewModel() {
    private val localState = MutableStateFlow(restoreLocalState(savedStateHandle))
    private val glossaryResults = MutableStateFlow<List<IngredientEntry>>(emptyList())
    private val totalTermsCount = MutableStateFlow(0)
    private var glossarySearchJob: Job? = null

    private val topCombo =
        combine(
            localState,
            entitlementRepository.tier,
            profileRepository.observeProfiles(),
            preferencesRepository.settings,
        ) { local, tier, profiles, settings ->
            QuadState(local, tier, profiles, settings)
        }

    val uiState: StateFlow<ProfilesUiState> =
        combine(topCombo, glossaryResults, totalTermsCount) { quad, glossary, termsCount ->
            val selectedId =
                quad.profiles.firstOrNull { it.id == quad.settings.activeSingleProfileId }?.id
                    ?: quad.profiles.firstOrNull()?.id
                    ?: 1L
            ProfilesUiState(
                subTab = quad.local.subTab,
                tier = quad.tier,
                isBillingLive = entitlementRepository.isBillingLive,
                profiles = quad.profiles,
                selectedProfileId = selectedId,
                familySweepEnabled = quad.tier == AppTier.PRO && quad.settings.familySweepEnabled,
                glossaryQuery = quad.local.query,
                glossaryFilter = quad.local.filter,
                glossaryResults = glossary,
                totalIndexedTermsCount = termsCount,
                selectedGlossaryEntry = quad.local.selectedEntry,
                statusMessage = quad.local.statusMessage,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ProfilesUiState(),
        )

    init {
        viewModelScope.launch(Dispatchers.Default) {
            profileRepository.ensureDefaultProfile()
            totalTermsCount.value = catalogRepository.totalSearchableTermsCount()
            runGlossarySearch()
        }
    }

    fun dispatch(action: ProfilesAction) {
        when (action) {
            is ProfilesAction.UpdateGlossaryQuery,
            is ProfilesAction.SelectGlossaryFilter,
            is ProfilesAction.SelectGlossaryEntry,
            is ProfilesAction.SelectSubTab,
            ProfilesAction.ClearStatusMessage,
            -> handleUiAndGlossaryAction(action)
            else -> handleProfileMemberAction(action)
        }
    }

    private fun handleUiAndGlossaryAction(action: ProfilesAction) {
        when (action) {
            is ProfilesAction.SelectSubTab -> {
                savedStateHandle[KEY_SUB_TAB] = action.tab.name
                localState.value = localState.value.copy(subTab = action.tab)
            }
            is ProfilesAction.UpdateGlossaryQuery -> {
                val clamped = action.query.take(120)
                savedStateHandle[KEY_QUERY] = clamped
                localState.value = localState.value.copy(query = clamped)
                scheduleGlossarySearch(debounce = true)
            }
            is ProfilesAction.SelectGlossaryFilter -> {
                savedStateHandle[KEY_FILTER] = action.filter.name
                localState.value = localState.value.copy(filter = action.filter)
                scheduleGlossarySearch(debounce = false)
            }
            is ProfilesAction.SelectGlossaryEntry -> {
                savedStateHandle[KEY_SELECTED_ENTRY_ID] = action.entry?.id
                localState.value = localState.value.copy(selectedEntry = action.entry)
            }
            ProfilesAction.ClearStatusMessage ->
                localState.value = localState.value.copy(statusMessage = null)
            else -> Unit
        }
    }

    private fun handleProfileMemberAction(action: ProfilesAction) {
        when (action) {
            is ProfilesAction.SelectProfile ->
                viewModelScope.launch { preferencesRepository.setActiveSingleProfileId(action.profileId) }
            is ProfilesAction.TogglePreset ->
                viewModelScope.launch { profileRepository.togglePresetOnProfile(action.profileId, action.preset) }
            is ProfilesAction.AddCustomAvoid -> addCustomAvoidTerm(action.profileId, action.term)
            is ProfilesAction.RemoveCustomAvoid -> removeCustomAvoidTerm(action.profileId, action.term)
            is ProfilesAction.AddFamilyMember ->
                addFamilyMember(action.name, action.presets, action.customAvoidTerms)
            is ProfilesAction.ToggleMemberActive ->
                viewModelScope.launch { profileRepository.toggleMemberActive(action.profileId) }
            is ProfilesAction.DeleteMember ->
                viewModelScope.launch { profileRepository.deleteFamilyMember(action.profileId) }
            is ProfilesAction.SetFamilySweep ->
                viewModelScope.launch { preferencesRepository.setFamilySweepEnabled(action.enabled) }
            ProfilesAction.UnlockProPreview -> unlockProPreview()
            else -> Unit
        }
    }

    private fun addCustomAvoidTerm(
        profileId: Long,
        term: String,
    ) {
        val clean = term.trim()
        if (clean.length < 2) {
            localState.value =
                localState.value.copy(
                    statusMessage =
                    profilesStr(
                        appContext,
                        R.string.profiles_error_watchword_short,
                        "Custom avoid watchwords must be at least 2 characters.",
                    ),
                )
            return
        }
        viewModelScope.launch {
            profileRepository.addCustomAvoidTerm(profileId, clean)
        }
    }

    private fun scheduleGlossarySearch(debounce: Boolean) {
        glossarySearchJob?.cancel()
        glossarySearchJob =
            viewModelScope.launch(Dispatchers.Default) {
                if (debounce) delay(120)
                runGlossarySearch()
            }
    }

    private fun removeCustomAvoidTerm(
        profileId: Long,
        term: String,
    ) {
        viewModelScope.launch {
            profileRepository.removeCustomAvoidTerm(profileId, term)
        }
    }

    private fun addFamilyMember(
        name: String,
        presets: Set<DietaryPreset>,
        customAvoidTerms: List<String>,
    ) {
        viewModelScope.launch {
            if (entitlementRepository.tier.value != AppTier.PRO) {
                localState.value =
                    localState.value.copy(
                        statusMessage =
                        profilesStr(
                            appContext,
                            R.string.profiles_pro_required_family,
                            "Multi-member family profiles are included with LabelRay Pro.",
                        ),
                    )
                return@launch
            }
            val newId = profileRepository.addFamilyMember(name, presets, customAvoidTerms)
            preferencesRepository.setActiveSingleProfileId(newId)
            preferencesRepository.setFamilySweepEnabled(true)
            localState.value =
                localState.value.copy(
                    statusMessage =
                    profilesStr(
                        appContext,
                        R.string.profiles_banner_added_member,
                        "Added family profile \"$name\".",
                        name,
                    ),
                )
        }
    }

    private fun unlockProPreview() {
        viewModelScope.launch {
            entitlementRepository.setPreviewTier(AppTier.PRO)
            localState.value =
                localState.value.copy(
                    statusMessage =
                    profilesStr(
                        appContext,
                        R.string.profiles_banner_pro_unlocked,
                        "LabelRay Pro features unlocked.",
                    ),
                )
        }
    }

    private suspend fun runGlossarySearch() {
        val current = localState.value
        val results =
            catalogRepository.searchGlossary(
                query = current.query,
                categoryFilter = current.filter.id,
                limit = 80,
            )
        glossaryResults.value = results
        val savedEntryId = savedStateHandle.get<String>(KEY_SELECTED_ENTRY_ID)
        if (savedEntryId != null && localState.value.selectedEntry == null) {
            val direct = results.firstOrNull { it.id == savedEntryId }
            val restored = direct ?: catalogRepository.getEntryById(savedEntryId)
            if (restored != null) {
                localState.value = localState.value.copy(selectedEntry = restored)
            }
        }
    }

    private data class LocalProfilesState(
        val subTab: ProfilesSubTab = ProfilesSubTab.PROFILES,
        val query: String = "",
        val filter: GlossaryFilter = GlossaryFilter.ALL,
        val selectedEntry: IngredientEntry? = null,
        val statusMessage: String? = null,
    )

    private data class QuadState(
        val local: LocalProfilesState,
        val tier: AppTier,
        val profiles: List<FamilyMemberProfile>,
        val settings: UserSettings,
    )

    companion object {
        private const val KEY_SUB_TAB = "profiles_sub_tab"
        private const val KEY_QUERY = "profiles_glossary_query"
        private const val KEY_FILTER = "profiles_glossary_filter"
        private const val KEY_SELECTED_ENTRY_ID = "profiles_selected_entry_id"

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
        ): ProfilesViewModel = ProfilesViewModel(
            catalogRepository = container.catalogRepository,
            profileRepository = container.profileRepository,
            preferencesRepository = container.preferencesRepository,
            entitlementRepository = container.entitlementRepository,
            savedStateHandle = savedStateHandle,
            appContext = container.applicationContext,
        )

        private fun restoreLocalState(savedStateHandle: SavedStateHandle): LocalProfilesState {
            val subTab =
                runCatching {
                    ProfilesSubTab.valueOf(savedStateHandle.get<String>(KEY_SUB_TAB).orEmpty())
                }.getOrDefault(ProfilesSubTab.PROFILES)
            val filter =
                runCatching {
                    GlossaryFilter.valueOf(savedStateHandle.get<String>(KEY_FILTER).orEmpty())
                }.getOrDefault(GlossaryFilter.ALL)
            val query = savedStateHandle.get<String>(KEY_QUERY).orEmpty()
            return LocalProfilesState(subTab = subTab, query = query, filter = filter)
        }
    }
}

private fun profilesStr(
    appContext: Context?,
    @StringRes resId: Int,
    fallback: String,
    vararg args: Any,
): String {
    val ctx = appContext?.let { AppLocaleManager.localizedContext(it) } ?: return fallback
    return if (args.isEmpty()) ctx.getString(resId) else ctx.getString(resId, *args)
}
