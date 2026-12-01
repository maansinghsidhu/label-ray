package io.appfactory.labelray

import android.content.Context
import android.content.Intent
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import io.appfactory.labelray.platform.AppTier
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows

@RunWith(RobolectricTestRunner::class)
class MainActivityLifecycleTest {
    @After
    fun tearDown() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = AppContainer.from(context)
        runBlocking {
            container.entitlementRepository.setPreviewTier(AppTier.FREE)
            container.preferencesRepository.setAutoSaveScans(false)
        }
    }

    @Test
    fun mainActivity_handlesSharedTextIntentAndRecreatesCleanly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sendIntent =
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, "Ingredients: Rolled oats, whey powder, E471.")
            }
        val controller = Robolectric.buildActivity(MainActivity::class.java, sendIntent).setup()
        val container = AppContainer.from(context)

        val deadline = System.currentTimeMillis() + 5_000L
        while (System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            if (container.activeSession.latestAnalysis.value?.ocrEngineLabel == "Shared Text") {
                break
            }
            Thread.sleep(20L)
        }

        val analyzed = container.activeSession.latestAnalysis.value
        assertNotNull(analyzed)
        assertTrue(analyzed?.rawText?.contains("whey powder") == true)

        controller.recreate()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertFalse(controller.get().isFinishing)
        controller.destroy()
    }
}
