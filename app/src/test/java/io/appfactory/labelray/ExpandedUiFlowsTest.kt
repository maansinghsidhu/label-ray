package io.appfactory.labelray

import android.content.Context
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import io.appfactory.labelray.platform.AppTier
import io.appfactory.labelray.ui.LabelRayApp
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ExpandedUiFlowsTest {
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
            container.preferencesRepository.setAutoSaveScans(false)
        }
    }

    @After
    fun tearDown() {
        runBlocking {
            container.entitlementRepository.setPreviewTier(AppTier.FREE)
            container.preferencesRepository.setAutoSaveScans(false)
        }
    }

    @Test
    fun scan_pasteLabel_inspectCard_andUnlockProStructuredParser() {
        composeRule.setContent {
            LabelRayApp(container = container)
        }
        composeRule.waitUntil(timeoutMillis = 8_000) {
            composeRule.onAllNodesWithText("Save").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("Paste Label").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Analyze Offline").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Analyze Offline").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(isDialog()).fetchSemanticsNodes().isEmpty()
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule
                .onAllNodesWithText("Analyzed Pasted Label offline.")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        composeRule.waitUntil(timeoutMillis = 8_000) {
            composeRule.onAllNodesWithText("Inspect Card").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Inspect Card").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule
                .onAllNodesWithText("Multi-Field Structured Label Parser", substring = true)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Multi-Field Structured Label Parser", substring = true).assertIsDisplayed()

        composeRule.onNodeWithText("Explore LabelRay Pro").performScrollTo()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Explore LabelRay Pro").performSemanticsAction(SemanticsActions.OnClick)

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Subscription & Plans").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Upgrade with Yearly ($14.99)").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            container.entitlementRepository.tier.value == AppTier.PRO
        }
        composeRule.onNodeWithContentDescription("Back").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Inspect Card").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Inspect Card").performScrollTo().performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule
                .onAllNodesWithText("Parsed Ingredients", substring = true)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule
            .onNodeWithText("Cross-Contact / May Contain Warnings", substring = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("Parsed Ingredients", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun profiles_glossaryEmptyStateAndClearSearch() {
        composeRule.setContent {
            LabelRayApp(container = container)
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Profiles").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("E-Numbers & INCI").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNode(hasSetTextAction()).performTextInput("zzzznotanadditive999")

        composeRule.waitUntil(timeoutMillis = 5_000) {
            runCatching {
                composeRule
                    .onNode(hasScrollToIndexAction())
                    .performScrollToNode(hasText("No Matching E-Numbers or INCI Terms"))
            }.isSuccess ||
                composeRule
                    .onAllNodesWithText("No Matching E-Numbers or INCI Terms")
                    .fetchSemanticsNodes()
                    .isNotEmpty()
        }
        composeRule.onNodeWithText("No Matching E-Numbers or INCI Terms").assertIsDisplayed()

        composeRule.onNodeWithText("Clear search").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(" • ", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("No Matching E-Numbers or INCI Terms").assertDoesNotExist()
    }

    @Test
    fun scan_saveScan_loadCompareAndDeleteFromHistory() {
        composeRule.setContent {
            LabelRayApp(container = container)
        }
        composeRule.waitUntil(timeoutMillis = 8_000) {
            composeRule.onAllNodesWithText("Save").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("Save").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText("Save") and hasAnyAncestor(isDialog())).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNode(hasText("Save") and hasAnyAncestor(isDialog())).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(isDialog()).fetchSemanticsNodes().isEmpty()
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Saved to History & Pantry Audit.").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("Compare").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("History").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Batch Pantry Audit", substring = true).fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Artisan Oat & Choco Cookie"))
        composeRule.onNodeWithText("Artisan Oat & Choco Cookie").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Delete saved scan", substring = true).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Delete Saved Scan?").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNode(hasText("Delete") and hasAnyAncestor(isDialog())).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("No Saved Scans Yet").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("No Saved Scans Yet").assertIsDisplayed()
    }
}
