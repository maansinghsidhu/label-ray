package io.appfactory.labelray

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import io.appfactory.labelray.domain.model.DemoLabelBenchSamples
import io.appfactory.labelray.domain.model.DietaryPreset
import io.appfactory.labelray.domain.model.FamilyMemberProfile
import io.appfactory.labelray.domain.model.OverallVerdict
import io.appfactory.labelray.domain.model.ScanMode
import io.appfactory.labelray.platform.AppTier
import io.appfactory.labelray.ui.LabelRayApp
import io.appfactory.labelray.ui.theme.ThemePreference
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CatalogAndDatabaseTest {
    private val composeRule = createComposeRule()
    private var composeContainer: AppContainer? = null

    private val cleanupRule =
        object : ExternalResource() {
            override fun after() {
                composeContainer?.let { active ->
                    active.database.close()
                    active.visionEngine.close()
                }
                composeContainer = null
            }
        }

    @get:Rule
    val ruleChain: RuleChain = RuleChain.outerRule(cleanupRule).around(composeRule)

    @Test
    fun catalog_seedsFullENumberAllergenAndInciDatabaseWithFtsSearch() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val container = AppContainer(context)
            try {
                val matcher = container.catalogRepository.ensureSeededAndGetMatcher()
                val totalTerms = container.catalogRepository.totalSearchableTermsCount()

                assertTrue("Expected >= 4500 searchable terms, got $totalTerms", totalTerms >= 4500)

                val e471Hits = container.catalogRepository.searchGlossary("E471")
                assertTrue(e471Hits.any { it.code == "E471" })

                val caseinHits = container.catalogRepository.searchGlossary("casein")
                assertTrue(caseinHits.isNotEmpty())

                val parfumHits = container.catalogRepository.searchGlossary("parfum", categoryFilter = "COSMETIC")
                assertTrue(parfumHits.isNotEmpty())

                val cookie = DemoLabelBenchSamples.samples[0]
                val analysis =
                    matcher.analyze(
                        rawText = cookie.rawText,
                        scanMode = ScanMode.FOOD,
                        profiles =
                        listOf(
                            FamilyMemberProfile(
                                id = 1L,
                                name = "Shopper",
                                presets = setOf(DietaryPreset.VEGAN, DietaryPreset.DAIRY_FREE),
                            ),
                        ),
                        ocrTokens = cookie.simulatedTokens,
                    )
                assertEquals(OverallVerdict.AVOID, analysis.overallVerdict)
                assertTrue(analysis.avoidCount >= 1)
                assertTrue(analysis.ambiguousCount >= 1)
            } finally {
                container.database.close()
                container.visionEngine.close()
            }
        }
    }

    @Test
    fun profiles_displaysGlossarySearchAndProFamilySweep() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = AppContainer(context).also { composeContainer = it }
        runBlocking {
            container.entitlementRepository.setPreviewTier(AppTier.PRO)
        }

        composeRule.setContent {
            LabelRayApp(container = container)
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Profiles").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Multi-Member Family Sweep").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Multi-Member Family Sweep").assertIsDisplayed()

        composeRule.onNodeWithText("E-Numbers & INCI").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("All").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("E-Numbers").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun appRoot_rendersCleanlyUnderDarkThemeAnd150PercentFontScale() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = AppContainer(context).also { composeContainer = it }
        runBlocking {
            container.preferencesRepository.setThemePreference(ThemePreference.DARK)
        }

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity.density, fontScale = 1.5f),
            ) {
                LabelRayApp(container = container)
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Scan").assertIsDisplayed()
        composeRule.waitUntil(timeoutMillis = 8_000) {
            composeRule.onAllNodesWithText("Inspect Card").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Inspect Card").performScrollTo().assertIsDisplayed()
    }
}
