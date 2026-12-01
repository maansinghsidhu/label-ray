package io.appfactory.labelray

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import io.appfactory.labelray.platform.AppTier
import io.appfactory.labelray.ui.LabelRayApp
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LabelRayFlowsUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var container: AppContainer

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        container = AppContainer(context)
        runBlocking {
            container.entitlementRepository.refreshEntitlements()
            container.entitlementRepository.setPreviewTier(AppTier.FREE)
            container.accountAuthRepository.signOut()
            container.accountAuthRepository.clearStatusMessage()
        }
    }

    @After
    fun tearDown() {
        container.database.close()
        container.visionEngine.close()
    }

    @Test
    fun navigation_switchesAcrossAllFourDestinations() {
        composeRule.setContent {
            LabelRayApp(container = container)
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Cosmetic INCI").assertIsDisplayed()

        composeRule.onNodeWithText("Compare").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Compare & Pantry Lab").assertIsDisplayed()

        composeRule.onNodeWithText("Profiles").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Profiles & Additive Glossary").assertIsDisplayed()

        composeRule.onNodeWithText("Settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Settings & Tier Preview").assertIsDisplayed()

        composeRule.onNodeWithText("Scan").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Food").assertIsDisplayed()
    }

    @Test
    fun compare_unlocksProPreviewAndLoadsSamplePair() {
        composeRule.setContent {
            LabelRayApp(container = container)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Compare").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Preview Pro (Free Until Play Launch)").assertIsDisplayed()

        composeRule.onNodeWithText("Preview Pro (Free Until Play Launch)").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Load Sample A/B Pair").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Load Sample A/B Pair").assertIsDisplayed().performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Artisan Oat & Choco Cookie").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Artisan Oat & Choco Cookie").assertIsDisplayed()
        composeRule.onNodeWithText("Organic Olive & Fig Oat Bar").assertIsDisplayed()
    }

    @Test
    fun settings_tierSwitchTogglesFreeAndProPreview() {
        composeRule.setContent {
            LabelRayApp(container = container)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Free Tier Active").assertIsDisplayed()

        composeRule.onAllNodes(isToggleable())[0].performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Pro Preview Active").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Pro Preview Active").assertIsDisplayed()

        composeRule.onAllNodes(isToggleable())[0].performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Free Tier Active").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Free Tier Active").assertIsDisplayed()
    }

    @Test
    fun settings_accountSignInSyncAndSignOutFlow() {
        composeRule.setContent {
            LabelRayApp(container = container)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Settings").performClick()
        composeRule.waitForIdle()

        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Optional Account & Profile Sync"))
        composeRule.waitForIdle()

        val isPlayPreview =
            composeRule.onAllNodesWithText("Sign in with Google (Preview)").fetchSemanticsNodes().isNotEmpty()
        if (isPlayPreview) {
            composeRule.onNodeWithText("Sign in with Google (Preview)").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithText("Google Sign-In Preview").assertIsDisplayed()
            composeRule.onNodeWithText("Continue with Google").performClick()
        } else {
            composeRule.onNodeWithText("Create Local Vault Profile").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithText("Local Vault Profile").assertIsDisplayed()
            composeRule.onNodeWithText("Save Profile").performClick()
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Sign Out").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Sign Out"))
        composeRule.onNodeWithText("Sync Profiles").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Sign Out"))
        composeRule.onNodeWithText("Sign Out").assertIsDisplayed().performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Sign Out").fetchSemanticsNodes().isEmpty()
        }
        val expectedSignedOutLabel =
            if (isPlayPreview) "Sign in with Google (Preview)" else "Create Local Vault Profile"
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(expectedSignedOutLabel))
        composeRule.onNodeWithText(expectedSignedOutLabel).assertIsDisplayed()
    }
}
