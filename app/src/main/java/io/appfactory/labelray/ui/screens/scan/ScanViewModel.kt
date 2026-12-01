package io.appfactory.labelray.ui.screens.scan

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import io.appfactory.labelray.AppContainer
import io.appfactory.labelray.data.repository.ScanHistoryRepository
import io.appfactory.labelray.data.repository.resolveEffectiveProfilesForScan
import io.appfactory.labelray.domain.engine.IngredientMatcher
import io.appfactory.labelray.domain.engine.ScanMetadata
import io.appfactory.labelray.domain.model.DemoLabelBenchSamples
import io.appfactory.labelray.domain.model.DemoLabelSample
import io.appfactory.labelray.domain.model.FamilyMemberProfile
import io.appfactory.labelray.domain.model.IngredientSeverity
import io.appfactory.labelray.domain.model.LabelScanAnalysis
import io.appfactory.labelray.domain.model.MatchedIngredientHighlight
import io.appfactory.labelray.domain.model.OcrTokenBox
import io.appfactory.labelray.domain.model.OverallVerdict
import io.appfactory.labelray.domain.model.ScanMode
import io.appfactory.labelray.platform.AppTier
import io.appfactory.labelray.platform.ImageBitmapUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.IOException

sealed interface ScanAction {
    data class SetMode(val mode: ScanMode) : ScanAction

    data class LaunchLiveMode(val mode: ScanMode) : ScanAction

    data object ToggleTorch : ScanAction

    data object ToggleFrozen : ScanAction

    data class CaptureFrozenFrame(val bitmap: ImageBitmap?) : ScanAction

    data object MarkCameraUnavailable : ScanAction

    data object PrepareLiveCamera : ScanAction

    data class SetUseDemoBench(val enabled: Boolean) : ScanAction

    data class SelectHighlight(val highlight: MatchedIngredientHighlight?) : ScanAction

    data class SetShowStructuredSheet(val show: Boolean) : ScanAction

    data object ClearStatusBanner : ScanAction

    data object PinShelfA : ScanAction

    data object PinShelfB : ScanAction

    data object UnlockProPreview : ScanAction

    data class LoadSample(val sample: DemoLabelSample, val keepLiveCamera: Boolean = false) : ScanAction

    data class AnalyzeCustomText(val rawText: String, val sourceLabel: String = "Pasted Label") : ScanAction

    data class SaveScan(val productName: String, val addToPantryAudit: Boolean) : ScanAction

    data class SaveBarcode(val barcode: String, val productName: String, val brand: String) : ScanAction
}

data class ScanUiState(
    val scanMode: ScanMode = ScanMode.FOOD,
    val tier: AppTier = AppTier.FREE,
    val isBillingLive: Boolean = false,
    val profiles: List<FamilyMemberProfile> = emptyList(),
    val effectiveProfiles: List<FamilyMemberProfile> = emptyList(),
    val familySweepActive: Boolean = false,
    val allergenHapticsEnabled: Boolean = true,
    val torchEnabled: Boolean = false,
    val isFrozen: Boolean = false,
    val frozenFrame: ImageBitmap? = null,
    val isCameraUnavailable: Boolean = false,
    val useDemoBench: Boolean = false,
    val activeSampleId: String? = null,
    val isAnalyzingPhoto: Boolean = false,
    val previewImage: ImageBitmap? = null,
    val analysis: LabelScanAnalysis? = null,
    val selectedHighlight: MatchedIngredientHighlight? = null,
    val showStructuredSheet: Boolean = false,
    val avoidLockEventCount: Long = 0L,
    val statusBanner: String? = null,
)

class ScanViewModel(
    private val container: AppContainer,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val catalogRepository = container.catalogRepository
    private val profileRepository = container.profileRepository
    private val scanHistoryRepository = container.scanHistoryRepository
    private val preferencesRepository = container.preferencesRepository
    private val entitlementRepository = container.entitlementRepository
    private val visionEngine = container.visionEngine
    private val activeSession = container.activeSession

    private val localControls = MutableStateFlow(restoreControls(savedStateHandle))
    private var lastAvoidSignature: String = ""
    private var lastAutoSavedSignature: String = ""
    private var cachedMatcher: IngredientMatcher? = null
    private var activeAnalysisJob: Job? = null
    private var hasExplicitAnalysisRequest: Boolean = false

    @Volatile
    private var latestLiveFrame: ImageBitmap? = null

    private val analysisPair =
        combine(activeSession.latestAnalysis, activeSession.previewImage) { analysis, preview ->
            analysis to preview
        }

    val uiState: StateFlow<ScanUiState> =
        combine(
            entitlementRepository.tier,
            profileRepository.observeProfiles(),
            preferencesRepository.settings,
            analysisPair,
            localControls,
        ) { tier, profiles, settings, (latestAnalysis, previewImg), controls ->
            val effective = resolveEffectiveProfilesForScan(tier, profiles, settings)
            ScanUiState(
                scanMode = controls.scanMode,
                tier = tier,
                isBillingLive = entitlementRepository.isBillingLive,
                profiles = profiles,
                effectiveProfiles = effective,
                familySweepActive = tier == AppTier.PRO && settings.familySweepEnabled && effective.size > 1,
                allergenHapticsEnabled = settings.allergenHapticsEnabled,
                torchEnabled = controls.torchEnabled,
                isFrozen = controls.isFrozen,
                frozenFrame = controls.frozenFrame,
                isCameraUnavailable = controls.cameraUnavailable,
                useDemoBench = controls.useDemoBench,
                activeSampleId = controls.activeSampleId,
                isAnalyzingPhoto = controls.isAnalyzingPhoto,
                previewImage = previewImg,
                analysis = latestAnalysis,
                selectedHighlight = controls.selectedHighlight,
                showStructuredSheet = controls.showStructuredSheet,
                avoidLockEventCount = controls.avoidLockEventCount,
                statusBanner = controls.statusBanner,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ScanUiState(),
        )

    init {
        activeAnalysisJob =
            viewModelScope.launch {
                profileRepository.ensureDefaultProfile()
                cachedMatcher = catalogRepository.ensureSeededAndGetMatcher()
                if (!hasExplicitAnalysisRequest && activeSession.latestAnalysis.value == null) {
                    val customRaw = savedStateHandle.get<String>(KEY_CUSTOM_RAW)
                    val savedBarcode = savedStateHandle.get<String>(KEY_CUSTOM_BARCODE)
                    if (!customRaw.isNullOrBlank() || !savedBarcode.isNullOrBlank()) {
                        val source = savedStateHandle.get<String>(KEY_CUSTOM_SOURCE) ?: "Restored Label"
                        val productName = savedStateHandle.get<String>(KEY_CUSTOM_PRODUCT)
                        val tokens = decodeTokens(savedStateHandle.get<String>(KEY_CUSTOM_TOKENS))
                        reAnalyzeText(
                            AnalysisRequest(
                                rawText = customRaw.orEmpty(),
                                tokens = tokens,
                                metadata =
                                ScanMetadata(
                                    detectedBarcode = savedBarcode,
                                    knownBarcodeProductName = productName,
                                    ocrEngineLabel = source,
                                ),
                            ),
                        )
                    } else {
                        val sampleId = localControls.value.activeSampleId
                        val sample =
                            DemoLabelBenchSamples.samples.firstOrNull { it.id == sampleId }
                                ?: DemoLabelBenchSamples.samples.first()
                        loadDemoSampleSync(
                            sample = sample,
                            keepLiveCamera = true,
                            preserveMode = savedStateHandle.contains(KEY_SCAN_MODE),
                        )
                    }
                }
            }
    }

    fun dispatch(action: ScanAction) {
        when (action) {
            is ScanAction.SetMode -> handleSetMode(action.mode)
            is ScanAction.LaunchLiveMode -> {
                hasExplicitAnalysisRequest = true
                activeAnalysisJob?.cancel()
                savedStateHandle[KEY_SCAN_MODE] = action.mode.name
                savedStateHandle[KEY_USE_DEMO] = false
                localControls.value =
                    localControls.value.copy(scanMode = action.mode, useDemoBench = false, isFrozen = false)
                clearDemoAnalysisForLiveCamera()
            }
            ScanAction.UnlockProPreview -> {
                viewModelScope.launch {
                    entitlementRepository.setPreviewTier(AppTier.PRO)
                    localControls.value =
                        localControls.value.copy(
                            statusBanner = "Pro Preview unlocked — test all Pro AI & Family features.",
                        )
                }
            }
            ScanAction.ToggleTorch ->
                localControls.value = localControls.value.copy(torchEnabled = !localControls.value.torchEnabled)
            ScanAction.ToggleFrozen -> {
                localControls.value = toggleFrozenControls(localControls.value, latestLiveFrame)
            }
            is ScanAction.CaptureFrozenFrame -> {
                localControls.value = captureFrozenControls(localControls.value, action.bitmap)
            }
            ScanAction.MarkCameraUnavailable -> {
                savedStateHandle[KEY_USE_DEMO] = true
                localControls.value = localControls.value.copy(cameraUnavailable = true, useDemoBench = true)
            }
            ScanAction.PrepareLiveCamera -> clearDemoAnalysisForLiveCamera()
            is ScanAction.SetUseDemoBench -> handleUseDemoBench(action.enabled)
            is ScanAction.SelectHighlight ->
                localControls.value = localControls.value.copy(selectedHighlight = action.highlight)
            is ScanAction.SetShowStructuredSheet -> {
                savedStateHandle[KEY_SHOW_SHEET] = action.show
                localControls.value = localControls.value.copy(showStructuredSheet = action.show)
            }
            ScanAction.ClearStatusBanner ->
                localControls.value = localControls.value.copy(statusBanner = null)
            else -> dispatchAnalysisOrSaveAction(action)
        }
    }

    private fun clearDemoAnalysisForLiveCamera() {
        if (activeSession.latestAnalysis.value?.ocrEngineLabel == DEMO_ENGINE_LABEL) {
            activeSession.clearLatest()
            savedStateHandle[KEY_SHOW_SHEET] = false
            localControls.value =
                localControls.value.copy(
                    isFrozen = false,
                    frozenFrame = null,
                    selectedHighlight = null,
                    showStructuredSheet = false,
                )
        }
    }

    private fun handleUseDemoBench(enabled: Boolean) {
        savedStateHandle[KEY_USE_DEMO] = enabled
        localControls.value =
            localControls.value.copy(
                useDemoBench = enabled,
                isFrozen = if (enabled) false else localControls.value.isFrozen,
                frozenFrame = if (enabled) null else localControls.value.frozenFrame,
            )
        if (!enabled) {
            clearDemoAnalysisForLiveCamera()
        } else if (activeSession.latestAnalysis.value == null) {
            val sampleId = localControls.value.activeSampleId
            val sample =
                DemoLabelBenchSamples.samples.firstOrNull { it.id == sampleId }
                    ?: DemoLabelBenchSamples.samples.first()
            hasExplicitAnalysisRequest = true
            activeAnalysisJob?.cancel()
            activeAnalysisJob =
                viewModelScope.launch {
                    loadDemoSampleSync(sample, keepLiveCamera = true, preserveMode = true)
                }
        }
    }

    private fun dispatchAnalysisOrSaveAction(action: ScanAction) {
        when (action) {
            ScanAction.PinShelfA ->
                activeSession.latestAnalysis.value?.let {
                    activeSession.assignShelfA(it)
                    localControls.value = localControls.value.copy(statusBanner = "Pinned to Compare Slot A.")
                }
            ScanAction.PinShelfB ->
                activeSession.latestAnalysis.value?.let {
                    activeSession.assignShelfB(it)
                    localControls.value = localControls.value.copy(statusBanner = "Pinned to Compare Slot B.")
                }
            is ScanAction.LoadSample -> {
                hasExplicitAnalysisRequest = true
                activeAnalysisJob?.cancel()
                activeAnalysisJob =
                    viewModelScope.launch {
                        loadDemoSampleSync(action.sample, action.keepLiveCamera, preserveMode = false)
                    }
            }
            is ScanAction.AnalyzeCustomText -> analyzeCustomText(action.rawText, action.sourceLabel)
            is ScanAction.SaveScan ->
                activeSession.latestAnalysis.value?.let { current ->
                    viewModelScope.launch {
                        val msg = saveScanHelper(scanHistoryRepository, current, action)
                        localControls.value = localControls.value.copy(statusBanner = msg)
                    }
                }
            is ScanAction.SaveBarcode ->
                activeSession.latestAnalysis.value?.let { current ->
                    viewModelScope.launch {
                        scanHistoryRepository.rememberBarcode(
                            action.barcode,
                            action.productName,
                            action.brand,
                            current,
                        )
                        localControls.value =
                            localControls.value.copy(
                                statusBanner = "Saved barcode ${action.barcode} to local memory.",
                            )
                    }
                }
            else -> Unit
        }
    }

    suspend fun analyzeCameraBitmap(bitmap: Bitmap) {
        val controls = localControls.value
        if (controls.isFrozen || controls.useDemoBench) return
        if (!bitmap.isRecycled) {
            runCatching { bitmap.copy(Bitmap.Config.ARGB_8888, false)?.asImageBitmap() }
                .getOrNull()
                ?.let { latestLiveFrame = it }
        }
        val vision =
            try {
                visionEngine.analyzeBitmap(bitmap)
            } catch (_: IllegalStateException) {
                return
            }
        val knownProduct = vision.barcode?.let { scanHistoryRepository.lookupBarcode(it) }
        val effectiveText = vision.rawText.ifBlank { knownProduct?.lastRawIngredients.orEmpty() }
        if (effectiveText.isNotBlank() || !vision.barcode.isNullOrBlank()) {
            val result =
                reAnalyzeText(
                    AnalysisRequest(
                        rawText = effectiveText,
                        tokens = vision.tokens,
                        metadata =
                        ScanMetadata(
                            detectedBarcode = vision.barcode,
                            knownBarcodeProductName = knownProduct?.productName,
                            ocrEngineLabel = vision.ocrEngineName,
                        ),
                        previewImage = null,
                        allowAutoSave = true,
                    ),
                )
            if (result != null) {
                persistRestorableAnalysis(savedStateHandle, result)
            }
        }
    }

    fun analyzeImageUri(
        context: Context,
        uri: Uri,
    ) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            savedStateHandle[KEY_USE_DEMO] = true
            savedStateHandle[KEY_ACTIVE_SAMPLE] = null
            localControls.value =
                localControls.value.copy(
                    isAnalyzingPhoto = true,
                    useDemoBench = true,
                    activeSampleId = null,
                    statusBanner = "Scanning shared photo offline...",
                )
            var bitmap: Bitmap? = null
            var thumbBitmap: Bitmap? = null
            val banner =
                try {
                    bitmap = ImageBitmapUtils.decodeUprightBitmapFromUri(appContext, uri)
                    if (bitmap == null) {
                        "Could not decode image URI."
                    } else {
                        thumbBitmap = ImageBitmapUtils.createPreviewThumbnail(bitmap)
                        val thumb = thumbBitmap?.asImageBitmap()
                        val vision = visionEngine.analyzeBitmap(bitmap)
                        val known = vision.barcode?.let { scanHistoryRepository.lookupBarcode(it) }
                        val text = vision.rawText.ifBlank { known?.lastRawIngredients.orEmpty() }
                        if (text.isBlank() && vision.barcode.isNullOrBlank()) {
                            activeSession.setPreviewImage(thumb)
                            "No readable text found. Try sharper light or Paste Label."
                        } else {
                            val meta =
                                ScanMetadata(
                                    detectedBarcode = vision.barcode,
                                    knownBarcodeProductName = known?.productName,
                                    ocrEngineLabel = vision.ocrEngineName,
                                )
                            reAnalyzeText(
                                AnalysisRequest(text, vision.tokens, meta, previewImage = thumb, allowAutoSave = true),
                            )?.let { persistRestorableAnalysis(savedStateHandle, it) }
                            "Scanned photo via ${vision.ocrEngineName}."
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: IOException) {
                    "Could not read selected image file."
                } catch (_: OutOfMemoryError) {
                    "Image too large to process on available memory."
                } catch (_: SecurityException) {
                    "Image access permission expired. Re-select or paste label."
                } catch (_: RuntimeException) {
                    "Could not analyze image. Try sharper light or Paste Label."
                } finally {
                    if (bitmap != null && bitmap !== thumbBitmap) bitmap.recycle()
                }
            localControls.value = localControls.value.copy(isAnalyzingPhoto = false, statusBanner = banner)
        }
    }

    private fun handleSetMode(mode: ScanMode) {
        hasExplicitAnalysisRequest = true
        savedStateHandle[KEY_SCAN_MODE] = mode.name
        localControls.value = localControls.value.copy(scanMode = mode)
        val current = activeSession.latestAnalysis.value ?: return
        activeAnalysisJob?.cancel()
        activeAnalysisJob =
            viewModelScope.launch {
                val updated =
                    reAnalyzeText(
                        AnalysisRequest(
                            rawText = current.rawText,
                            tokens = current.ocrTokens,
                            metadata =
                            ScanMetadata(
                                detectedBarcode = current.detectedBarcode,
                                knownBarcodeProductName = current.knownBarcodeProductName,
                                ocrEngineLabel = current.ocrEngineLabel,
                            ),
                            overrideMode = mode,
                            previewImage = activeSession.previewImage.value,
                        ),
                    )
                if (updated != null && current.ocrEngineLabel != DEMO_ENGINE_LABEL) {
                    persistRestorableAnalysis(savedStateHandle, updated)
                }
            }
    }

    private suspend fun loadDemoSampleSync(
        sample: DemoLabelSample,
        keepLiveCamera: Boolean,
        preserveMode: Boolean,
    ) {
        val effectiveMode = if (preserveMode) localControls.value.scanMode else sample.scanMode
        val nextUseDemo = if (keepLiveCamera) localControls.value.useDemoBench else true
        savedStateHandle[KEY_SCAN_MODE] = effectiveMode.name
        savedStateHandle[KEY_USE_DEMO] = nextUseDemo
        savedStateHandle[KEY_ACTIVE_SAMPLE] = sample.id
        clearRestorableCustomState(savedStateHandle)
        localControls.value =
            localControls.value.copy(
                scanMode = effectiveMode,
                useDemoBench = nextUseDemo,
                activeSampleId = sample.id,
                statusBanner = if (keepLiveCamera) null else "Loaded sample: ${sample.title}",
            )
        val knownName = sample.barcode?.let { scanHistoryRepository.lookupBarcode(it)?.productName }
        reAnalyzeText(
            AnalysisRequest(
                rawText = sample.rawText,
                tokens = sample.simulatedTokens,
                metadata =
                ScanMetadata(
                    detectedBarcode = sample.barcode,
                    knownBarcodeProductName = knownName ?: sample.title,
                    ocrEngineLabel = DEMO_ENGINE_LABEL,
                ),
                overrideMode = effectiveMode,
                previewImage = null,
            ),
        )
    }

    private fun analyzeCustomText(
        rawText: String,
        sourceLabel: String,
    ) {
        hasExplicitAnalysisRequest = true
        val clamped = rawText.take(MAX_LABEL_TEXT_CHARS)
        savedStateHandle[KEY_USE_DEMO] = true
        savedStateHandle[KEY_ACTIVE_SAMPLE] = null
        activeAnalysisJob?.cancel()
        activeAnalysisJob =
            viewModelScope.launch {
                localControls.value =
                    localControls.value.copy(
                        useDemoBench = true,
                        activeSampleId = null,
                        statusBanner = "Analyzed $sourceLabel offline.",
                    )
                val result =
                    reAnalyzeText(
                        AnalysisRequest(
                            rawText = clamped,
                            metadata = ScanMetadata(ocrEngineLabel = sourceLabel),
                            previewImage = null,
                            allowAutoSave = true,
                        ),
                    )
                result?.let { persistRestorableAnalysis(savedStateHandle, it) }
            }
    }

    private suspend fun reAnalyzeText(request: AnalysisRequest): LabelScanAnalysis? {
        val clamped = request.rawText.take(MAX_LABEL_TEXT_CHARS)
        val settings = preferencesRepository.settings.first()
        val mode = request.overrideMode ?: localControls.value.scanMode
        val tier = entitlementRepository.tier.value

        val result =
            withContext(Dispatchers.Default) {
                val matcher = cachedMatcher ?: catalogRepository.ensureSeededAndGetMatcher().also { cachedMatcher = it }
                val allProfiles = profileRepository.getProfilesOnce()
                val effectiveProfiles = resolveEffectiveProfilesForScan(tier, allProfiles, settings)
                matcher.analyze(
                    rawText = clamped,
                    scanMode = mode,
                    profiles = effectiveProfiles,
                    ocrTokens = request.tokens,
                    metadata = request.metadata,
                )
            }
        activeSession.publishLatest(result, request.previewImage)

        if (request.allowAutoSave && settings.autoSaveScans) {
            lastAutoSavedSignature = maybeAutoSaveResult(scanHistoryRepository, result, lastAutoSavedSignature)
        }

        val avoidSig =
            result.highlights
                .filter { it.severity == IngredientSeverity.AVOID }
                .joinToString(",") { it.id }
        if (result.overallVerdict == OverallVerdict.AVOID &&
            avoidSig.isNotEmpty() &&
            avoidSig != lastAvoidSignature
        ) {
            lastAvoidSignature = avoidSig
            localControls.value =
                localControls.value.copy(avoidLockEventCount = localControls.value.avoidLockEventCount + 1)
        } else if (avoidSig.isEmpty()) {
            lastAvoidSignature = ""
        }
        return result
    }

    private data class AnalysisRequest(
        val rawText: String,
        val tokens: List<OcrTokenBox> = emptyList(),
        val metadata: ScanMetadata = ScanMetadata(),
        val overrideMode: ScanMode? = null,
        val previewImage: ImageBitmap? = null,
        val allowAutoSave: Boolean = false,
    )

    companion object {
        const val MAX_LABEL_TEXT_CHARS: Int = 32_768
        private const val MAX_SAVED_STATE_TEXT: Int = 8_192
        private const val MAX_SAVED_TOKENS: Int = 32
        private const val DEMO_ENGINE_LABEL: String = "Demo Bench AR"
        private const val KEY_SCAN_MODE = "scan_mode"
        private const val KEY_USE_DEMO = "scan_use_demo_bench"
        private const val KEY_ACTIVE_SAMPLE = "scan_active_sample_id"
        private const val KEY_SHOW_SHEET = "scan_show_structured_sheet"
        private const val KEY_CUSTOM_RAW = "scan_custom_raw_text"
        private const val KEY_CUSTOM_SOURCE = "scan_custom_source_label"
        private const val KEY_CUSTOM_BARCODE = "scan_custom_barcode"
        private const val KEY_CUSTOM_PRODUCT = "scan_custom_product"
        private const val KEY_CUSTOM_TOKENS = "scan_custom_tokens"

        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(
                modelClass: Class<T>,
                extras: CreationExtras,
            ): T = ScanViewModel(container, extras.createSavedStateHandle()) as T

            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val handle = SavedStateHandle()
                return ScanViewModel(container, handle) as T
            }
        }

        private fun restoreControls(handle: SavedStateHandle): LocalScanControls {
            val mode =
                runCatching {
                    ScanMode.valueOf(handle.get<String>(KEY_SCAN_MODE).orEmpty())
                }.getOrDefault(ScanMode.FOOD)
            val useDemo = handle.get<Boolean>(KEY_USE_DEMO) ?: false
            val activeSample =
                if (handle.contains(KEY_ACTIVE_SAMPLE)) {
                    handle.get<String>(KEY_ACTIVE_SAMPLE)
                } else {
                    DemoLabelBenchSamples.samples.first().id
                }
            val showSheet = handle.get<Boolean>(KEY_SHOW_SHEET) ?: false
            return LocalScanControls(
                scanMode = mode,
                useDemoBench = useDemo,
                activeSampleId = activeSample,
                showStructuredSheet = showSheet,
            )
        }

        private fun persistRestorableAnalysis(
            handle: SavedStateHandle,
            analysis: LabelScanAnalysis,
        ) {
            handle[KEY_CUSTOM_RAW] = analysis.rawText.take(MAX_SAVED_STATE_TEXT)
            handle[KEY_CUSTOM_SOURCE] = analysis.ocrEngineLabel
            handle[KEY_CUSTOM_BARCODE] = analysis.detectedBarcode
            handle[KEY_CUSTOM_PRODUCT] = analysis.knownBarcodeProductName
            val compactTokens = analysis.ocrTokens.take(MAX_SAVED_TOKENS)
            handle[KEY_CUSTOM_TOKENS] =
                if (compactTokens.isEmpty()) {
                    null
                } else {
                    runCatching { Json.encodeToString(compactTokens) }.getOrNull()
                }
        }

        private fun clearRestorableCustomState(handle: SavedStateHandle) {
            handle[KEY_CUSTOM_RAW] = null
            handle[KEY_CUSTOM_SOURCE] = null
            handle[KEY_CUSTOM_BARCODE] = null
            handle[KEY_CUSTOM_PRODUCT] = null
            handle[KEY_CUSTOM_TOKENS] = null
        }

        private fun decodeTokens(encoded: String?): List<OcrTokenBox> {
            if (encoded.isNullOrBlank()) return emptyList()
            return runCatching { Json.decodeFromString<List<OcrTokenBox>>(encoded) }.getOrDefault(emptyList())
        }
    }
}

private data class LocalScanControls(
    val scanMode: ScanMode = ScanMode.FOOD,
    val torchEnabled: Boolean = false,
    val isFrozen: Boolean = false,
    val frozenFrame: ImageBitmap? = null,
    val cameraUnavailable: Boolean = false,
    val useDemoBench: Boolean = false,
    val activeSampleId: String? = DemoLabelBenchSamples.samples.first().id,
    val isAnalyzingPhoto: Boolean = false,
    val selectedHighlight: MatchedIngredientHighlight? = null,
    val showStructuredSheet: Boolean = false,
    val avoidLockEventCount: Long = 0L,
    val statusBanner: String? = null,
)

private fun toggleFrozenControls(
    current: LocalScanControls,
    latestLiveFrame: ImageBitmap?,
): LocalScanControls {
    val nextFrozen = !current.isFrozen
    val nextFrame = if (nextFrozen) current.frozenFrame ?: latestLiveFrame else null
    return current.copy(isFrozen = nextFrozen, frozenFrame = nextFrame)
}

private fun captureFrozenControls(
    current: LocalScanControls,
    bitmap: ImageBitmap?,
): LocalScanControls = if (current.isFrozen && bitmap != null) {
    current.copy(frozenFrame = bitmap)
} else {
    current
}

private suspend fun maybeAutoSaveResult(
    repository: ScanHistoryRepository,
    result: LabelScanAnalysis,
    previousSignature: String,
): String {
    val hasContent = result.rawText.isNotBlank() || !result.detectedBarcode.isNullOrBlank()
    val sig = "${result.detectedBarcode.orEmpty()}|${result.rawText.take(240)}|${result.scanMode.name}"
    return if (!hasContent || sig == previousSignature) {
        previousSignature
    } else {
        val name =
            result.knownBarcodeProductName
                ?: result.structuredFields.productTitleGuess
                ?: result.detectedBarcode?.let { "Scanned Barcode $it" }
                ?: "Scanned Label"
        repository.saveScan(result, name, addToPantryAudit = false)
        sig
    }
}

private suspend fun saveScanHelper(
    repository: ScanHistoryRepository,
    analysis: LabelScanAnalysis,
    action: ScanAction.SaveScan,
): String {
    repository.saveScan(analysis, action.productName, action.addToPantryAudit)
    return if (action.addToPantryAudit) {
        "Saved to History & Pantry Audit."
    } else {
        "Saved to Scan History & Barcode Memory."
    }
}
