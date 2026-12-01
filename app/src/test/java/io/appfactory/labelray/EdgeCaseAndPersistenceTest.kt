package io.appfactory.labelray

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Looper
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import io.appfactory.labelray.domain.export.PantryAuditExporter
import io.appfactory.labelray.domain.model.DietaryPreset
import io.appfactory.labelray.domain.model.OverallVerdict
import io.appfactory.labelray.domain.model.SavedScanRecord
import io.appfactory.labelray.domain.model.ScanMode
import io.appfactory.labelray.platform.AppTier
import io.appfactory.labelray.platform.ImageBitmapUtils
import io.appfactory.labelray.platform.PdfAuditPrinter
import io.appfactory.labelray.platform.YuvPlaneData
import io.appfactory.labelray.ui.screens.compare.CompareAction
import io.appfactory.labelray.ui.screens.compare.CompareTab
import io.appfactory.labelray.ui.screens.compare.CompareUiState
import io.appfactory.labelray.ui.screens.compare.CompareViewModel
import io.appfactory.labelray.ui.screens.profiles.ProfilesSubTab
import io.appfactory.labelray.ui.screens.profiles.ProfilesUiState
import io.appfactory.labelray.ui.screens.profiles.ProfilesViewModel
import io.appfactory.labelray.ui.screens.scan.ScanAction
import io.appfactory.labelray.ui.screens.scan.ScanViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import java.nio.ByteBuffer

@RunWith(RobolectricTestRunner::class)
class EdgeCaseAndPersistenceTest {
    private lateinit var context: Context
    private lateinit var container: AppContainer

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
        container.database.close()
        container.visionEngine.close()
    }

    @Test
    fun yuv420PlanesToNv21_respectsRowAndPixelStridesAndRejectsInvalidBuffers() {
        val yBytes =
            byteArrayOf(1, 2, 3, 4, 99, 99) +
                byteArrayOf(11, 12, 13, 14, 99, 99) +
                byteArrayOf(21, 22, 23, 24, 99, 99) +
                byteArrayOf(31, 32, 33, 34, 99, 99)
        val uBytes = byteArrayOf(0x10, 0x7F, 0x11, 0x7F, 0x12, 0x7F, 0x13, 0x7F)
        val vBytes = byteArrayOf(0x20, 0x7F, 0x21, 0x7F, 0x22, 0x7F, 0x23, 0x7F)

        val yPlane = YuvPlaneData(ByteBuffer.wrap(yBytes), rowStride = 6, pixelStride = 1)
        val uPlane = YuvPlaneData(ByteBuffer.wrap(uBytes), rowStride = 4, pixelStride = 2)
        val vPlane = YuvPlaneData(ByteBuffer.wrap(vBytes), rowStride = 4, pixelStride = 2)

        val nv21 = ImageBitmapUtils.convertYuv420PlanesToNv21(4, 4, yPlane, uPlane, vPlane)
        assertNotNull(nv21)
        assertEquals(24, nv21?.size)

        val expected =
            byteArrayOf(1, 2, 3, 4, 11, 12, 13, 14) +
                byteArrayOf(21, 22, 23, 24, 31, 32, 33, 34) +
                byteArrayOf(0x20, 0x10, 0x21, 0x11, 0x22, 0x12, 0x23, 0x13)
        assertArrayEquals(expected, nv21)

        assertNull(ImageBitmapUtils.convertYuv420PlanesToNv21(0, 4, yPlane, uPlane, vPlane))
        val truncatedY = YuvPlaneData(ByteBuffer.allocate(8), rowStride = 6, pixelStride = 1)
        assertNull(ImageBitmapUtils.convertYuv420PlanesToNv21(4, 4, truncatedY, uPlane, vPlane))
        val truncatedUv = YuvPlaneData(ByteBuffer.allocate(2), rowStride = 4, pixelStride = 2)
        assertNull(ImageBitmapUtils.convertYuv420PlanesToNv21(4, 4, yPlane, truncatedUv, vPlane))
    }

    @Test
    fun decodeUprightBitmapFromUri_handlesMissingUriSafely() {
        val missingUri = Uri.parse("content://io.appfactory.labelray.missing/photo.jpg")
        val bitmap =
            runBlocking {
                ImageBitmapUtils.decodeUprightBitmapFromUri(context, missingUri)
            }
        assertNull(bitmap)
    }

    @Test
    fun pdfAuditPrinterAndCsvExporter_sanitizeFormulasAndGenerateMultiPagePdf() {
        val specialNames =
            listOf(
                "=SUM(A1)",
                "+cmd",
                "-danger",
                "@macro",
                "Control\u0000\u0007Char\nItem",
                "LongProductName_".repeat(7).take(100),
            )
        val items =
            (0 until 16).map { index ->
                val name = specialNames.getOrElse(index) { "Audit Pantry Item #$index" }
                SavedScanRecord(
                    id = (index + 1).toLong(),
                    productName = name,
                    barcode = "50123456789%02d".format(index),
                    scanMode = ScanMode.FOOD,
                    overallVerdict = OverallVerdict.AVOID,
                    avoidCount = 2,
                    ambiguousCount = 1,
                    safeCount = 3,
                    rawText = "Ingredients: Wheat flour, whey powder, E471.",
                    summaryNotes = "AVOID: Whey Powder",
                    isInPantryAudit = true,
                    createdAtEpochMs = 1_700_000_000_000L + index * 1_000L,
                )
            }

        val csv = PantryAuditExporter.toCsv(items)
        assertTrue(csv.contains("\"'=SUM(A1)\""))
        assertTrue(csv.contains("\"'+cmd\""))
        assertTrue(csv.contains("\"'-danger\""))
        assertTrue(csv.contains("\"'@macro\""))

        val pdfFile =
            runBlocking {
                PdfAuditPrinter.writeAuditPdf(context, items, "Family Scope Long Profile Name")
            }
        assertTrue(pdfFile.exists())
        assertTrue(pdfFile.length() > 0L)
        val header = ByteArray(5)
        pdfFile.inputStream().use { stream ->
            val read = stream.read(header)
            assertEquals(5, read)
        }
        assertEquals("%PDF-", String(header, Charsets.US_ASCII))
    }

    @Test
    fun familyProfileRepository_preservesPipeInCustomAvoidTerms() {
        runBlocking {
            container.profileRepository.addFamilyMember(
                name = "Kid",
                presets = setOf(DietaryPreset.VEGAN),
                customAvoidTerms = listOf("palm|kernel", "stevia"),
            )
            val profiles = container.profileRepository.getProfilesOnce()
            val kid = profiles.first { it.name == "Kid" }
            assertEquals(listOf("palm|kernel", "stevia"), kid.customAvoidTerms)
        }
    }

    @Test
    fun catalogRepository_escapesLikeWildcardsInFallbackSearch() {
        runBlocking {
            val percentHits = container.catalogRepository.searchGlossary("%", categoryFilter = "ALL", limit = 20)
            assertTrue(
                percentHits.all { entry ->
                    entry.canonicalName.contains('%') ||
                        entry.code?.contains('%') == true ||
                        entry.synonyms.any { it.contains('%') }
                },
            )

            val underscoreHits = container.catalogRepository.searchGlossary("_", categoryFilter = "ALL", limit = 20)
            assertTrue(
                underscoreHits.all { entry ->
                    entry.canonicalName.contains('_') ||
                        entry.code?.contains('_') == true ||
                        entry.synonyms.any { it.contains('_') }
                },
            )
        }
    }

    @Test
    fun catalogRepository_searchGlossaryFiltersCategoryBeforeLimitTruncation() {
        runBlocking {
            val cosmeticTop = container.catalogRepository.searchGlossary("", categoryFilter = "COSMETIC", limit = 20)
            assertEquals(20, cosmeticTop.size)
            assertTrue(cosmeticTop.all { it.domain == "COSMETIC" })

            val cosmeticAcids =
                container.catalogRepository.searchGlossary("acid", categoryFilter = "COSMETIC", limit = 10)
            assertTrue(cosmeticAcids.isNotEmpty())
            assertTrue(cosmeticAcids.all { it.domain == "COSMETIC" })
        }
    }

    @Test
    fun scanViewModel_toggleFrozenCapturesAndClearsLastLiveFrame() {
        val store = ViewModelStore()
        val factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T = ScanViewModel(
                    container = container,
                    savedStateHandle = SavedStateHandle(),
                ) as T
            }
        val scanVm = ViewModelProvider(store, factory)[ScanViewModel::class.java]
        var latestState = scanVm.uiState.value
        val job =
            CoroutineScope(Dispatchers.Main.immediate).launch {
                scanVm.uiState.collect { latestState = it }
            }
        val frame = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        try {
            scanVm.dispatch(ScanAction.SetUseDemoBench(false))
            runBlocking { scanVm.analyzeCameraBitmap(frame) }
            scanVm.dispatch(ScanAction.ToggleFrozen)
            awaitMainCondition { latestState.isFrozen && latestState.frozenFrame != null }

            scanVm.dispatch(ScanAction.ToggleFrozen)
            awaitMainCondition { !latestState.isFrozen && latestState.frozenFrame == null }
        } finally {
            job.cancel()
            store.clear()
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            frame.recycle()
        }
    }

    @Test
    fun viewModels_restoreSavedStateHandleAndClearDemoOnLiveCamera() {
        verifyScanViewModelRestorationAndAutoSave()
        verifyCompareAndProfilesRestoration()
    }

    private fun verifyScanViewModelRestorationAndAutoSave() {
        val scanSavedState =
            SavedStateHandle().apply {
                set("scan_mode", "COSMETIC_INCI")
                set("scan_use_demo_bench", true)
            }
        val scanVm = ScanViewModel(container = container, savedStateHandle = scanSavedState)

        var sawRestoredState = false
        val scanJob =
            CoroutineScope(Dispatchers.Main.immediate).launch {
                scanVm.uiState.collect { state ->
                    if (state.scanMode == ScanMode.COSMETIC_INCI && state.useDemoBench) {
                        sawRestoredState = true
                    }
                }
            }
        var savedScans: List<SavedScanRecord> = emptyList()
        val scansJob =
            CoroutineScope(Dispatchers.Main.immediate).launch {
                container.scanHistoryRepository.observeSavedScans().collect { savedScans = it }
            }

        try {
            awaitMainCondition {
                sawRestoredState && container.activeSession.latestAnalysis.value?.ocrEngineLabel == "Demo Bench AR"
            }

            scanVm.dispatch(ScanAction.PrepareLiveCamera)
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            assertNull(container.activeSession.latestAnalysis.value)

            runBlocking {
                container.preferencesRepository.setAutoSaveScans(true)
                container.preferencesRepository.settings.first { it.autoSaveScans }
            }
            scanVm.dispatch(ScanAction.AnalyzeCustomText("Ingredients: whey powder, oats", "Pasted Label"))
            awaitMainCondition { savedScans.any { it.rawText.contains("whey powder") } }
        } finally {
            scanJob.cancel()
            scansJob.cancel()
        }
    }

    private fun verifyCompareAndProfilesRestoration() {
        val compareVm =
            CompareViewModel(
                container = container,
                savedStateHandle = SavedStateHandle().apply { set("compare_selected_tab", "HISTORY") },
            )
        val profilesSavedState =
            SavedStateHandle().apply {
                set("profiles_sub_tab", "GLOSSARY")
                set("profiles_glossary_query", "E471")
            }
        val profilesVm =
            ProfilesViewModel(
                catalogRepository = container.catalogRepository,
                profileRepository = container.profileRepository,
                preferencesRepository = container.preferencesRepository,
                entitlementRepository = container.entitlementRepository,
                savedStateHandle = profilesSavedState,
            )

        var compareState = CompareUiState()
        val compareJob =
            CoroutineScope(Dispatchers.Main.immediate).launch {
                compareVm.uiState.collect { compareState = it }
            }
        var profilesState = ProfilesUiState()
        val profilesJob =
            CoroutineScope(Dispatchers.Main.immediate).launch {
                profilesVm.uiState.collect { profilesState = it }
            }

        try {
            awaitMainCondition {
                compareState.selectedTab == CompareTab.HISTORY && compareState.savedScans.isNotEmpty()
            }
            compareVm.dispatch(CompareAction.ExportMarkdown(context))
            awaitMainCondition { compareState.exportFeedback != null }

            awaitMainCondition {
                profilesState.subTab == ProfilesSubTab.GLOSSARY &&
                    profilesState.glossaryQuery == "E471" &&
                    profilesState.glossaryResults.isNotEmpty()
            }
            assertEquals(ProfilesSubTab.GLOSSARY, profilesState.subTab)
            assertEquals("E471", profilesState.glossaryQuery)
            assertTrue(profilesState.glossaryResults.any { it.code == "E471" })
        } finally {
            compareJob.cancel()
            profilesJob.cancel()
        }
    }

    private inline fun awaitMainCondition(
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
        assertTrue("Timed out waiting for async ViewModel condition", predicate())
    }
}
