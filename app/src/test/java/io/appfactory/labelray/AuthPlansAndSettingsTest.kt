package io.appfactory.labelray

import android.content.Context
import android.net.Uri
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import io.appfactory.labelray.data.repository.getSavedScansOnce
import io.appfactory.labelray.data.repository.insertScanRecord
import io.appfactory.labelray.data.repository.upsertBarcodeRecord
import io.appfactory.labelray.domain.model.BarcodeMemoryRecord
import io.appfactory.labelray.domain.model.DietaryPreset
import io.appfactory.labelray.domain.model.FamilyMemberProfile
import io.appfactory.labelray.domain.model.OverallVerdict
import io.appfactory.labelray.domain.model.SavedScanRecord
import io.appfactory.labelray.domain.model.ScanMode
import io.appfactory.labelray.platform.AccountAuthRepository
import io.appfactory.labelray.platform.AccountAuthState
import io.appfactory.labelray.platform.AccountProfile
import io.appfactory.labelray.platform.AppTier
import io.appfactory.labelray.platform.AuthProvider
import io.appfactory.labelray.platform.AuthProviderMode
import io.appfactory.labelray.platform.AuthResult
import io.appfactory.labelray.platform.BillingPlan
import io.appfactory.labelray.platform.DeleteAccountResult
import io.appfactory.labelray.platform.ReauthMethod
import io.appfactory.labelray.ui.screens.auth.AuthScreen
import io.appfactory.labelray.ui.screens.plans.SubscriptionScreen
import io.appfactory.labelray.ui.screens.settings.SettingsAction
import io.appfactory.labelray.ui.screens.settings.SettingsScreen
import io.appfactory.labelray.ui.screens.settings.SettingsUiState
import io.appfactory.labelray.ui.screens.settings.SettingsViewModel
import io.appfactory.labelray.ui.theme.LabelRayTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import java.io.File

@RunWith(RobolectricTestRunner::class)
class AuthPlansAndSettingsTest {
    private val composeRule = createComposeRule()
    private lateinit var context: Context
    private lateinit var container: AppContainer
    private lateinit var fakeAuth: FakeAccountAuthRepository

    private val cleanupRule =
        object : ExternalResource() {
            override fun after() {
                if (::container.isInitialized) {
                    runBlocking {
                        container.entitlementRepository.setPreviewTier(AppTier.FREE)
                        container.preferencesRepository.setAutoSaveScans(false)
                    }
                    container.database.close()
                    container.visionEngine.close()
                }
            }
        }

    @get:Rule
    val ruleChain: RuleChain = RuleChain.outerRule(cleanupRule).around(composeRule)

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        container = AppContainer(context)
        fakeAuth = FakeAccountAuthRepository(supportsGoogle = true)
        runBlocking {
            container.entitlementRepository.setPreviewTier(AppTier.FREE)
            container.preferencesRepository.setAutoSaveScans(false)
        }
    }

    @Test
    fun settingsViewModel_authFlowsSyncAndLogoutPreserveLocalData() {
        val scanId =
            runBlocking {
                container.profileRepository.ensureDefaultProfile()
                container.scanHistoryRepository.insertScanRecord(
                    SavedScanRecord(
                        productName = "Local Oat Cookie",
                        barcode = "5001112223334",
                        scanMode = ScanMode.FOOD,
                        overallVerdict = OverallVerdict.SAFE,
                        avoidCount = 0,
                        ambiguousCount = 0,
                        safeCount = 3,
                        rawText = "Ingredients: Oats, water, sea salt.",
                        summaryNotes = "All clear",
                    ),
                )
            }
        assertTrue(scanId > 0L)

        val vm =
            SettingsViewModel(
                preferencesRepository = container.preferencesRepository,
                entitlementRepository = container.entitlementRepository,
                accountAuthRepository = fakeAuth,
                profileRepository = container.profileRepository,
                scanHistoryRepository = container.scanHistoryRepository,
            )
        var latestState = SettingsUiState()
        val job = CoroutineScope(Dispatchers.Main.immediate).launch { vm.uiState.collect { latestState = it } }
        try {
            var googleSuccess = false
            vm.dispatch(SettingsAction.SignInWithGoogle(context) { googleSuccess = true })
            awaitCondition { googleSuccess && latestState.authState.currentUser?.provider == AuthProvider.GOOGLE }

            vm.dispatch(SettingsAction.SignOut)
            awaitCondition { latestState.authState.currentUser == null }

            var createSuccess = false
            vm.dispatch(
                SettingsAction.CreateAccountWithEmail("Maya Lee", "maya@example.com", "secret123") {
                    createSuccess = true
                },
            )
            awaitCondition { createSuccess && latestState.authState.currentUser?.displayName == "Maya Lee" }

            vm.dispatch(SettingsAction.SignOut)
            awaitCondition { latestState.authState.currentUser == null }

            var emailSuccess = false
            vm.dispatch(
                SettingsAction.SignInWithEmail("maya@example.com", "secret123") { emailSuccess = true },
            )
            awaitCondition { emailSuccess && latestState.authState.currentUser?.email == "maya@example.com" }

            vm.dispatch(SettingsAction.SendPasswordReset("maya@example.com"))
            awaitCondition { fakeAuth.lastResetEmail == "maya@example.com" }
            assertEquals("Password reset link sent to maya@example.com.", latestState.authState.statusMessage)

            vm.dispatch(SettingsAction.SyncProfilesNow)
            awaitCondition { fakeAuth.syncedProfileCounts.isNotEmpty() }
            assertTrue(fakeAuth.syncedProfileCounts.last() >= 1)
            assertTrue((latestState.authState.currentUser?.lastSyncedProfileCount ?: 0) >= 1)

            vm.dispatch(SettingsAction.SignOut)
            awaitCondition { latestState.authState.currentUser == null }
            val preservedProfiles = runBlocking { container.profileRepository.getProfilesOnce() }
            val preservedScans = runBlocking { container.scanHistoryRepository.getSavedScansOnce() }
            assertTrue(preservedProfiles.isNotEmpty())
            assertEquals(1, preservedScans.size)
        } finally {
            job.cancel()
        }
    }

    @Test
    fun settingsViewModel_deleteAccountEmitsReauthBeforeWipeAndCompletesAfterReauth() {
        val vm =
            SettingsViewModel(
                preferencesRepository = container.preferencesRepository,
                entitlementRepository = container.entitlementRepository,
                accountAuthRepository = fakeAuth,
                profileRepository = container.profileRepository,
                scanHistoryRepository = container.scanHistoryRepository,
            )
        var latestState = SettingsUiState()
        val job = CoroutineScope(Dispatchers.Main.immediate).launch { vm.uiState.collect { latestState = it } }
        try {
            vm.dispatch(SettingsAction.SignInWithEmail("maya@example.com", "secret123"))
            awaitCondition { latestState.authState.currentUser?.email == "maya@example.com" }

            fakeAuth.nextDeleteResult =
                DeleteAccountResult.RequiresRecentLogin(
                    isGoogleProvider = false,
                    email = "maya@example.com",
                    message = "Please enter your password to confirm.",
                )
            vm.dispatch(SettingsAction.RequestDeleteAccount)
            awaitCondition { latestState.pendingReauth != null }
            assertEquals(false, latestState.pendingReauth?.isGoogleProvider)
            assertEquals("maya@example.com", latestState.pendingReauth?.email)
            assertNotNull(latestState.authState.currentUser)
            assertEquals(0, fakeAuth.wipeCount)

            fakeAuth.nextReauthError = "Incorrect password."
            vm.dispatch(SettingsAction.ReauthenticateAndDelete(ReauthMethod.Password("wrong-pw")))
            awaitCondition { latestState.pendingReauth?.errorMessage == "Incorrect password." }
            assertNotNull(latestState.authState.currentUser)
            assertEquals(0, fakeAuth.wipeCount)

            fakeAuth.nextReauthError = null
            fakeAuth.nextDeleteResult = DeleteAccountResult.Success
            vm.dispatch(SettingsAction.ReauthenticateAndDelete(ReauthMethod.Password("secret123")))
            awaitCondition { latestState.pendingReauth == null && latestState.authState.currentUser == null }
            assertEquals(1, fakeAuth.reauthEmailCalls)
            assertEquals(1, fakeAuth.wipeCount)

            vm.dispatch(SettingsAction.SignInWithGoogle(context))
            awaitCondition { latestState.authState.currentUser?.provider == AuthProvider.GOOGLE }
            fakeAuth.nextDeleteResult =
                DeleteAccountResult.RequiresRecentLogin(
                    isGoogleProvider = true,
                    email = "alex.rivera@gmail.com",
                    message = "Verify with Google.",
                )
            vm.dispatch(SettingsAction.RequestDeleteAccount)
            awaitCondition { latestState.pendingReauth?.isGoogleProvider == true }
            assertNotNull(latestState.authState.currentUser)

            fakeAuth.nextDeleteResult = DeleteAccountResult.Success
            vm.dispatch(SettingsAction.ReauthenticateAndDelete(ReauthMethod.Google(context)))
            awaitCondition { latestState.pendingReauth == null && latestState.authState.currentUser == null }
            assertEquals(1, fakeAuth.reauthGoogleCalls)
            assertEquals(2, fakeAuth.wipeCount)
        } finally {
            job.cancel()
        }
    }

    @Test
    fun settingsViewModel_subscriptionCacheClearAndBackupRoundTrip() {
        val backupFile = File.createTempFile("labelray_backup_", ".json", context.cacheDir)
        val backupUri = Uri.fromFile(backupFile)
        val vm =
            SettingsViewModel(
                container.preferencesRepository,
                container.entitlementRepository,
                fakeAuth,
                container.profileRepository,
                container.scanHistoryRepository,
            )
        var latestState = SettingsUiState()
        val job = CoroutineScope(Dispatchers.Main.immediate).launch { vm.uiState.collect { latestState = it } }
        try {
            runBlocking {
                container.profileRepository.ensureDefaultProfile()
                container.profileRepository.addFamilyMember("Sam", setOf(DietaryPreset.GLUTEN_FREE), listOf("malt"))
                container.scanHistoryRepository.insertScanRecord(
                    SavedScanRecord(
                        productName = "Granola Crunch",
                        barcode = "5099887766554",
                        scanMode = ScanMode.FOOD,
                        overallVerdict = OverallVerdict.CHECK,
                        avoidCount = 0,
                        ambiguousCount = 1,
                        safeCount = 2,
                        rawText = "Ingredients: Oats, honey.",
                        summaryNotes = "CHECK: Honey",
                    ),
                )
                container.scanHistoryRepository.upsertBarcodeRecord(
                    BarcodeMemoryRecord(
                        barcode = "5099887766554",
                        productName = "Granola Crunch",
                        brand = "Meadow",
                        scanMode = ScanMode.FOOD,
                        lastRawIngredients = "Oats, honey",
                        lastVerdict = OverallVerdict.CHECK,
                    ),
                )
            }
            awaitCondition { latestState.savedScanCount == 1 }
            vm.dispatch(SettingsAction.SelectPlan(BillingPlan.LIFETIME))
            awaitCondition { latestState.selectedPlan == BillingPlan.LIFETIME }
            vm.dispatch(SettingsAction.ActivateSelectedPlan)
            awaitCondition { latestState.tier == AppTier.PRO }
            assertTrue(latestState.localFeedbackMessage?.contains("Lifetime") == true)

            vm.dispatch(SettingsAction.ToggleProPreview(false))
            awaitCondition { latestState.tier == AppTier.FREE }
            vm.dispatch(SettingsAction.RestorePurchases)
            awaitCondition { latestState.localFeedbackMessage?.contains("No previous Pro purchase") == true }

            vm.exportBackupToUri(context, backupUri)
            awaitCondition { latestState.localFeedbackMessage?.startsWith("Exported ") == true }
            assertTrue(backupFile.length() > 0L)

            vm.dispatch(SettingsAction.ClearCachedScans)
            awaitCondition { latestState.savedScanCount == 0 }
            vm.importBackupFromUri(context, backupUri)
            awaitCondition {
                latestState.savedScanCount == 1 &&
                    latestState.localFeedbackMessage?.startsWith("Restored ") == true
            }
        } finally {
            job.cancel()
            backupFile.delete()
        }
    }

    @Test
    fun authAndSubscriptionScreens_verifyOfflineEscapePlansRestoreAndLegalModals() {
        val vm =
            SettingsViewModel(
                preferencesRepository = container.preferencesRepository,
                entitlementRepository = container.entitlementRepository,
                accountAuthRepository = fakeAuth,
                profileRepository = container.profileRepository,
                scanHistoryRepository = container.scanHistoryRepository,
            )
        var continuedOffline = false

        composeRule.setContent {
            var showPlans by remember { mutableStateOf(false) }
            LabelRayTheme {
                if (!showPlans) {
                    AuthScreen(
                        viewModel = vm,
                        onContinueOffline = {
                            continuedOffline = true
                            showPlans = true
                        },
                        onAuthCompleted = {},
                    )
                } else {
                    SubscriptionScreen(viewModel = vm, onBack = {}, onShowMessage = {})
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Account & Profile Sync").assertIsDisplayed()
        composeRule.onNodeWithText("Continue with Google").assertIsDisplayed()
        composeRule.onNodeWithText("Forgot Password?").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Continue Without Account (Offline Mode)").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Subscription & Plans").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(continuedOffline)

        composeRule.onNodeWithText("Monthly").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Yearly").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Lifetime").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Monthly").performScrollTo().performClick()
        composeRule.onNodeWithText("Upgrade with Monthly ($2.49)").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("Restore Purchases").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            vm.uiState.value.localFeedbackMessage != null
        }

        composeRule.onNodeWithText("Terms of Service").performScrollTo().performClick()
        composeRule.onNodeWithText("Informational Use Only", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Close").performClick()

        composeRule.onNodeWithText("Privacy Policy").performScrollTo().performClick()
        composeRule.onNodeWithText("On-Device Scanning First", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Close").performClick()
    }

    @Test
    fun settingsScreen_hidesDevFlagsByDefaultAndShowsLegalAndLogoutDialogs() {
        runBlocking { fakeAuth.signInWithGoogle(context) }
        val vm =
            SettingsViewModel(
                preferencesRepository = container.preferencesRepository,
                entitlementRepository = container.entitlementRepository,
                accountAuthRepository = fakeAuth,
                profileRepository = container.profileRepository,
                scanHistoryRepository = container.scanHistoryRepository,
            )

        composeRule.setContent {
            LabelRayTheme {
                SettingsScreen(viewModel = vm)
            }
        }
        composeRule.waitForIdle()

        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Developer / Preview"))
        assertTrue(composeRule.onAllNodesWithText("Preview Mode (Free ↔ Pro)").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Channel:", substring = true).fetchSemanticsNodes().isEmpty())

        composeRule.onNodeWithText("Developer / Preview").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Preview Mode (Free ↔ Pro)").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Channel:", substring = true))
        composeRule.onNodeWithText("Preview Mode (Free ↔ Pro)").assertIsDisplayed()

        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Privacy Policy"))
        composeRule.onNodeWithText("Privacy Policy").performClick()
        composeRule.onNodeWithText("On-Device Scanning First", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Close").performClick()

        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Terms of Service"))
        composeRule.onNodeWithText("Terms of Service").performClick()
        composeRule.onNodeWithText("Informational Use Only", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Close").performClick()

        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Open-Source Licenses"))
        composeRule.onNodeWithText("Open-Source Licenses").performClick()
        composeRule.onNodeWithText("Apache License 2.0", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Close").performClick()

        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Log Out"))
        composeRule.onNodeWithText("Log Out").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Log Out of Account?").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNode(hasText("Log Out") and hasAnyAncestor(isDialog())).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            fakeAuth.state.value.currentUser == null
        }
        assertNull(fakeAuth.state.value.currentUser)
    }

    private inline fun awaitCondition(
        timeoutMs: Long = 5_000L,
        crossinline predicate: () -> Boolean,
    ) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            if (predicate()) return
            Thread.sleep(20L)
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertTrue("Timed out waiting for async SettingsViewModel condition", predicate())
    }

    private class FakeAccountAuthRepository(
        supportsGoogle: Boolean,
    ) : AccountAuthRepository {
        private val _state =
            MutableStateFlow(
                AccountAuthState(
                    providerMode = AuthProviderMode.PLAY_CREDENTIAL_MANAGER_LIVE,
                    supportsGoogleSignIn = supportsGoogle,
                    supportsEmailAuth = true,
                    isLiveCloudConfigured = true,
                ),
            )
        override val state: StateFlow<AccountAuthState> = _state.asStateFlow()

        var lastResetEmail: String? = null
        val syncedProfileCounts = mutableListOf<Int>()
        var wipeCount: Int = 0
        var nextDeleteResult: DeleteAccountResult = DeleteAccountResult.Success
        var nextReauthError: String? = null
        var reauthGoogleCalls: Int = 0
        var reauthEmailCalls: Int = 0

        override suspend fun signInWithGoogle(
            activityContext: Context,
            previewName: String,
            previewEmail: String,
        ): AuthResult {
            val profile =
                AccountProfile(
                    id = "google-uid",
                    displayName = previewName,
                    email = previewEmail,
                    avatarInitials = "AR",
                    provider = AuthProvider.GOOGLE,
                )
            _state.value = _state.value.copy(currentUser = profile, statusMessage = "Signed in with Google.")
            return AuthResult.Success(profile)
        }

        override suspend fun signInWithEmail(
            email: String,
            password: String,
        ): AuthResult {
            val profile =
                AccountProfile(
                    id = "email-uid",
                    displayName = email.substringBefore("@"),
                    email = email,
                    avatarInitials = "ML",
                    provider = AuthProvider.EMAIL,
                )
            _state.value = _state.value.copy(currentUser = profile, statusMessage = "Signed in with Email.")
            return AuthResult.Success(profile)
        }

        override suspend fun createAccountWithEmail(
            displayName: String,
            email: String,
            password: String,
        ): AuthResult {
            val profile =
                AccountProfile(
                    id = "email-uid",
                    displayName = displayName,
                    email = email,
                    avatarInitials = "ML",
                    provider = AuthProvider.EMAIL,
                )
            _state.value = _state.value.copy(currentUser = profile, statusMessage = "Account created.")
            return AuthResult.Success(profile)
        }

        override suspend fun sendPasswordReset(email: String): Result<Unit> {
            lastResetEmail = email
            _state.value = _state.value.copy(statusMessage = "Password reset link sent to $email.")
            return Result.success(Unit)
        }

        override suspend fun signInLocalProfile(
            displayName: String,
            email: String?,
        ): AuthResult {
            val profile =
                AccountProfile(
                    id = "local-uid",
                    displayName = displayName,
                    email = email,
                    avatarInitials = "LV",
                    provider = AuthProvider.LOCAL_VAULT,
                )
            _state.value = _state.value.copy(currentUser = profile)
            return AuthResult.Success(profile)
        }

        override suspend fun reauthenticate(method: ReauthMethod): Result<Unit> {
            when (method) {
                is ReauthMethod.Google -> reauthGoogleCalls++
                is ReauthMethod.Password -> reauthEmailCalls++
            }
            return nextReauthError?.let { Result.failure(IllegalStateException(it)) } ?: Result.success(Unit)
        }

        override suspend fun syncProfiles(profiles: List<FamilyMemberProfile>): Result<Int> {
            syncedProfileCounts += profiles.size
            val current = _state.value.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
            _state.value =
                _state.value.copy(
                    currentUser =
                    current.copy(
                        lastSyncedEpochMs = System.currentTimeMillis(),
                        lastSyncedProfileCount = profiles.size,
                    ),
                    statusMessage = "Synced ${profiles.size} profile(s).",
                )
            return Result.success(profiles.size)
        }

        override suspend fun signOut() {
            _state.value = _state.value.copy(currentUser = null, statusMessage = "Signed out.")
        }

        override suspend fun deleteAccount(): DeleteAccountResult {
            val result = nextDeleteResult
            if (result == DeleteAccountResult.Success) {
                wipeCount++
                _state.value = _state.value.copy(currentUser = null, statusMessage = "Account deleted.")
            }
            return result
        }

        override fun clearStatusMessage() {
            _state.value = _state.value.copy(statusMessage = null)
        }
    }
}
