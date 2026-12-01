package io.appfactory.labelray

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Looper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import io.appfactory.labelray.data.repository.resolveEffectiveProfilesForScan
import io.appfactory.labelray.domain.model.DemoLabelBenchSamples
import io.appfactory.labelray.domain.model.DietaryPreset
import io.appfactory.labelray.domain.model.IngredientCategory
import io.appfactory.labelray.domain.model.IngredientOrigin
import io.appfactory.labelray.domain.model.IngredientSeverity
import io.appfactory.labelray.domain.model.MatchedIngredientHighlight
import io.appfactory.labelray.domain.model.NormalizedBoundingBox
import io.appfactory.labelray.domain.model.ScanMode
import io.appfactory.labelray.platform.AppTier
import io.appfactory.labelray.platform.ImageBitmapUtils
import io.appfactory.labelray.platform.YuvPlaneData
import io.appfactory.labelray.ui.components.ArHighlightOverlay
import io.appfactory.labelray.ui.screens.compare.CompareUiState
import io.appfactory.labelray.ui.screens.compare.CompareViewModel
import io.appfactory.labelray.ui.screens.scan.ScanAction
import io.appfactory.labelray.ui.screens.scan.ScanUiState
import io.appfactory.labelray.ui.screens.scan.ScanViewModel
import io.appfactory.labelray.ui.theme.LabelRayTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
import java.nio.ByteBuffer

@RunWith(RobolectricTestRunner::class)
class HardeningRegressionTest {
    private val composeRule = createComposeRule()

    private lateinit var context: Context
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
        context = ApplicationProvider.getApplicationContext()
        container = AppContainer(context)
        runBlocking {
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
    fun createPreviewThumbnail_returnsDistinctUnrecycledCopyAndAnalyzeImageUriSurvivesSmallPng() {
        val smallBitmap = Bitmap.createBitmap(120, 80, Bitmap.Config.ARGB_8888)
        val tempFile = File.createTempFile("labelray_small_", ".png", context.cacheDir)
        try {
            tempFile.outputStream().use { out ->
                assertTrue(smallBitmap.compress(Bitmap.CompressFormat.PNG, 100, out))
            }
            val thumb = ImageBitmapUtils.createPreviewThumbnail(smallBitmap)
            assertNotNull(thumb)
            assertTrue(thumb !== smallBitmap)
            assertFalse(thumb!!.isRecycled)

            val scanVm = ScanViewModel(container = container, savedStateHandle = SavedStateHandle())
            var latestState = ScanUiState()
            val job =
                CoroutineScope(Dispatchers.Main.immediate).launch {
                    scanVm.uiState.collect { latestState = it }
                }
            try {
                scanVm.analyzeImageUri(context, Uri.fromFile(tempFile))
                awaitMainCondition(timeoutMs = 8_000L) {
                    !latestState.isAnalyzingPhoto &&
                        latestState.statusBanner != null &&
                        latestState.statusBanner != "Scanning shared photo offline..."
                }
                assertFalse(latestState.isAnalyzingPhoto)
                assertNotNull(latestState.statusBanner)
                val preview = container.activeSession.previewImage.value
                if (preview != null) {
                    assertTrue(preview.width > 0)
                }
            } finally {
                job.cancel()
                thumb.recycle()
                if (!smallBitmap.isRecycled) smallBitmap.recycle()
            }
        } finally {
            tempFile.delete()
        }
    }

    @Test
    fun convertYuv420PlanesToNv21_rejectsNegativePixelStride() {
        val validY = YuvPlaneData(ByteBuffer.allocate(16), rowStride = 4, pixelStride = 1)
        val validU = YuvPlaneData(ByteBuffer.allocate(8), rowStride = 4, pixelStride = 2)
        val validV = YuvPlaneData(ByteBuffer.allocate(8), rowStride = 4, pixelStride = 2)

        val badY = YuvPlaneData(ByteBuffer.allocate(16), rowStride = 4, pixelStride = -1)
        val badU = YuvPlaneData(ByteBuffer.allocate(8), rowStride = 4, pixelStride = -1)
        val badV = YuvPlaneData(ByteBuffer.allocate(8), rowStride = 4, pixelStride = -1)

        assertNull(ImageBitmapUtils.convertYuv420PlanesToNv21(4, 4, badY, validU, validV))
        assertNull(ImageBitmapUtils.convertYuv420PlanesToNv21(4, 4, validY, badU, validV))
        assertNull(ImageBitmapUtils.convertYuv420PlanesToNv21(4, 4, validY, validU, badV))
    }

    @Test
    fun arHighlightOverlay_handlesZeroAndTinySizesAndNonFiniteBoxesWithoutCrash() {
        val highlight =
            MatchedIngredientHighlight(
                id = "test_whey",
                matchedText = "whey powder",
                canonicalName = "Whey Powder",
                code = null,
                severity = IngredientSeverity.AVOID,
                origin = IngredientOrigin.ANIMAL,
                category = IngredientCategory.ALLERGEN,
                plainEnglishSummary = "Dairy protein.",
                ambiguityNote = "",
                synonyms = listOf("whey"),
                triggeredReasons = listOf("Dairy-Free"),
                triggeredMembers = emptyList(),
                isCrossContactWarning = false,
                boxes =
                listOf(
                    NormalizedBoundingBox(Float.NaN, 0f, 1.5f, Float.POSITIVE_INFINITY),
                    NormalizedBoundingBox(0.99f, 0.99f, 0.5f, 0.2f),
                ),
            )

        composeRule.setContent {
            LabelRayTheme {
                Column {
                    Box(modifier = Modifier.size(0.dp)) {
                        ArHighlightOverlay(listOf(highlight), false, null, {})
                    }
                    Box(modifier = Modifier.size(4.dp)) {
                        ArHighlightOverlay(listOf(highlight), false, null, {})
                    }
                    Box(modifier = Modifier.size(220.dp)) {
                        ArHighlightOverlay(listOf(highlight), false, null, {})
                    }
                }
            }
        }
        composeRule.waitForIdle()

        val nodes =
            composeRule
                .onAllNodesWithContentDescription("Whey Powder, status Avoid. Double tap to inspect.")
                .fetchSemanticsNodes()
        assertTrue(nodes.isNotEmpty())
    }

    @Test
    fun compareViewModel_restoresBarcodeViaSavedStateHandleAndEnforcesActiveProfileScope() {
        runBlocking {
            container.entitlementRepository.setPreviewTier(AppTier.PRO)
            container.preferencesRepository.setFamilySweepEnabled(true)
            container.profileRepository.ensureDefaultProfile()
            val secondId =
                container.profileRepository.addFamilyMember(
                    name = "Guest",
                    presets = setOf(DietaryPreset.VEGAN, DietaryPreset.SOY_FREE),
                    customAvoidTerms = emptyList(),
                )
            container.profileRepository.toggleMemberActive(secondId)
            val profiles = container.profileRepository.getProfilesOnce()
            val settings = container.preferencesRepository.settings.first()

            val proEffective = resolveEffectiveProfilesForScan(AppTier.PRO, profiles, settings)
            assertEquals(1, proEffective.size)
            assertTrue(proEffective.all { it.isActive })

            val activeAll = profiles.map { it.copy(isActive = true) }
            val proAllActive = resolveEffectiveProfilesForScan(AppTier.PRO, activeAll, settings)
            assertEquals(2, proAllActive.size)

            val freeEffective = resolveEffectiveProfilesForScan(AppTier.FREE, activeAll, settings)
            assertEquals(1, freeEffective.size)
            assertEquals(activeAll.first().name, freeEffective.first().name)
        }

        val savedState =
            SavedStateHandle().apply {
                set("compare_left_barcode", "5449000000996")
                set("compare_left_title", "Test Soda")
            }
        val compareVm = CompareViewModel(container = container, savedStateHandle = savedState)
        var compareState = CompareUiState()
        val job =
            CoroutineScope(Dispatchers.Main.immediate).launch {
                compareVm.uiState.collect { compareState = it }
            }
        try {
            awaitMainCondition { compareState.shelfLeft?.detectedBarcode == "5449000000996" }
            assertEquals("5449000000996", compareState.shelfLeft?.detectedBarcode)
            assertEquals("Test Soda", compareState.shelfLeft?.knownBarcodeProductName)
        } finally {
            job.cancel()
        }
    }

    @Test
    fun scanViewModel_preservesOcrTokensAndModeAcrossSwitchAndLaunchLiveClearsDemo() {
        val savedStateHandle = SavedStateHandle()
        val scanVm = ScanViewModel(container = container, savedStateHandle = savedStateHandle)
        var state = ScanUiState()
        val job =
            CoroutineScope(Dispatchers.Main.immediate).launch {
                scanVm.uiState.collect { state = it }
            }
        val sample = DemoLabelBenchSamples.samples.first()
        try {
            scanVm.dispatch(ScanAction.LoadSample(sample))
            awaitMainCondition {
                state.useDemoBench &&
                    state.analysis?.detectedBarcode == sample.barcode &&
                    state.analysis?.ocrTokens?.isNotEmpty() == true
            }
            val expectedTokens = state.analysis?.ocrTokens.orEmpty()
            assertTrue(expectedTokens.isNotEmpty())

            scanVm.dispatch(ScanAction.SetMode(ScanMode.COSMETIC_INCI))
            awaitMainCondition {
                state.scanMode == ScanMode.COSMETIC_INCI &&
                    state.analysis?.scanMode == ScanMode.COSMETIC_INCI
            }
            assertEquals(expectedTokens, state.analysis?.ocrTokens)
        } finally {
            job.cancel()
        }

        container.activeSession.clearLatest()
        val recreatedVm = ScanViewModel(container = container, savedStateHandle = savedStateHandle)
        var recreatedState = ScanUiState()
        val recreatedJob =
            CoroutineScope(Dispatchers.Main.immediate).launch {
                recreatedVm.uiState.collect { recreatedState = it }
            }
        try {
            awaitMainCondition {
                recreatedState.scanMode == ScanMode.COSMETIC_INCI &&
                    recreatedState.analysis?.ocrEngineLabel == "Demo Bench AR"
            }
            assertEquals(ScanMode.COSMETIC_INCI, recreatedState.scanMode)
            assertEquals(ScanMode.COSMETIC_INCI, recreatedState.analysis?.scanMode)

            recreatedVm.dispatch(ScanAction.LaunchLiveMode(ScanMode.FOOD))
            awaitMainCondition {
                !recreatedState.useDemoBench &&
                    !recreatedState.isFrozen &&
                    recreatedState.analysis == null &&
                    recreatedState.scanMode == ScanMode.FOOD
            }
            assertFalse(recreatedState.useDemoBench)
            assertFalse(recreatedState.isFrozen)
            assertNull(recreatedState.analysis)
        } finally {
            recreatedJob.cancel()
        }
    }

    @Test
    fun visionEngine_closeAndInvalidBitmapsReturnEmptyWithoutThrowing() {
        container.visionEngine.close()
        val recycled = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888).apply { recycle() }
        val result = runBlocking { container.visionEngine.analyzeBitmap(recycled) }
        assertEquals("", result.rawText)
        assertNull(result.barcode)
    }

    private inline fun awaitMainCondition(
        timeoutMs: Long = 10_000L,
        crossinline predicate: () -> Boolean,
    ) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            if (predicate()) return
            Thread.sleep(20L)
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertTrue("Timed out waiting for async ViewModel condition", predicate())
    }
}
