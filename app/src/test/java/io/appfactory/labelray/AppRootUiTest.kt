package io.appfactory.labelray

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import io.appfactory.labelray.ui.LabelRayApp
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppRootUiTest {
    private val composeRule = createComposeRule()
    private var container: AppContainer? = null

    private val cleanupRule =
        object : ExternalResource() {
            override fun after() {
                container?.database?.close()
                container?.visionEngine?.close()
                container = null
            }
        }

    @get:Rule
    val ruleChain: RuleChain = RuleChain.outerRule(cleanupRule).around(composeRule)

    @Test
    fun appRoot_opensDirectlyIntoScannerWithZeroLoginWall() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val activeContainer = AppContainer(context).also { container = it }
        composeRule.setContent {
            LabelRayApp(container = activeContainer)
        }
        composeRule.onNodeWithText("Scan").assertIsDisplayed()
        composeRule.onNodeWithText("Food").assertIsDisplayed()
        composeRule.onNodeWithText("Cosmetic INCI").assertIsDisplayed()
    }
}
