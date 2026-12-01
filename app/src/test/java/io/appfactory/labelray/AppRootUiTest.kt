package io.appfactory.labelray

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import io.appfactory.labelray.ui.LabelRayApp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppRootUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun appRoot_opensDirectlyIntoScannerWithZeroLoginWall() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = AppContainer(context)
        composeRule.setContent {
            LabelRayApp(container = container)
        }
        composeRule.onNodeWithText("Scan").assertIsDisplayed()
        composeRule.onNodeWithText("Food").assertIsDisplayed()
        composeRule.onNodeWithText("Cosmetic INCI").assertIsDisplayed()
        container.database.close()
    }
}
