package io.appfactory.labelray

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import io.appfactory.labelray.platform.AppTier
import io.appfactory.labelray.ui.LabelRayApp
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LabelRayFlowsUiTest {
    private val composeRule = createComposeRule()
    private lateinit var container: AppContainer

    private val cleanupRule =
        object : ExternalResource() {
            override fun after() {
                if (::container.isInitialized) {
                    container.database.close()
                    container.visionEngine.close()
                }
            }
        }

    @get:Rule
    val ruleChain: RuleChain = RuleChain.outerRule(cleanupRule).around(composeRule)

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
        composeRule.onNode(hasText("Settings") and isHeading()).assertIsDisplayed()

        composeRule.onNodeWithText("Scan").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Food").assertIsDisplayed()
    }

    @Test
    fun compare_unlocksProViaSubscriptionScreenAndLoadsSamplePair() {
        composeRule.setContent {
            LabelRayApp(container = container)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Compare").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Explore LabelRay Pro").assertIsDisplayed().performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Subscription & Plans").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Upgrade with Yearly ($14.99)").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            container.entitlementRepository.tier.value == AppTier.PRO
        }
        composeRule.onNodeWithContentDescription("Back").performClick()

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
    fun settings_developerPreviewSwitchTogglesFreeAndPro() {
        composeRule.setContent {
            LabelRayApp(container = container)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Compare Plans & Upgrade").assertIsDisplayed()

        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Developer / Preview"))
        assertTrue(composeRule.onAllNodesWithText("Preview Mode (Free ↔ Pro)").fetchSemanticsNodes().isEmpty())

        composeRule.onNodeWithText("Developer / Preview").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Preview Mode (Free ↔ Pro)").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Preview Mode (Free ↔ Pro)"))

        val toggleNode = isToggleable() and hasAnyDescendant(hasText("Preview Mode (Free ↔ Pro)"))
        composeRule.onNode(toggleNode).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Source: PRO", substring = true).fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNode(toggleNode).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Source: FREE", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun settings_accountSignInSyncAndLogOutDialogFlow() {
        composeRule.setContent {
            LabelRayApp(container = container)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Settings").performClick()
        composeRule.waitForIdle()

        val isPlayFlavor =
            composeRule.onAllNodesWithText("Sign In / Create Account").fetchSemanticsNodes().isNotEmpty()
        val entryButtonLabel =
            if (isPlayFlavor) "Sign In / Create Account" else "Create Local Vault Profile"
        composeRule.onNodeWithText(entryButtonLabel).performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Account & Profile Sync").fetchSemanticsNodes().isNotEmpty()
        }
        if (isPlayFlavor) {
            composeRule.onNodeWithText("Continue with Google").performClick()
        } else {
            composeRule.onNodeWithText("Save Local Vault Profile").performScrollTo().performClick()
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Log Out").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Sync Now").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Log Out").assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Log Out of Account?").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNode(hasText("Log Out") and hasAnyAncestor(isDialog())).performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Log Out").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithText(entryButtonLabel).assertIsDisplayed()
    }
}
