package io.appfactory.labelray.ui.screens.scan

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import io.appfactory.labelray.AppContainer
import io.appfactory.labelray.R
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
import kotlinx.coroutines.CoroutineExceptionHandler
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

    data class AnalyzeCustomText(val rawText: String, val sourceLabel: String = "") : ScanAction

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

    private val localControls = MutableStateFlow(restoreScanControls(savedStateHandle))
    private var lastAvoidSignature: String = ""
    private var lastAutoSavedSignature: String = ""
    private var cachedMatcher: IngredientMatcher? = null
    private var activeAnalysisJob: Job? = null
    private var hasExplicitAnalysisRequest: Boolean = false
    private val storageErrorHandler =
        CoroutineExceptionHandler { _, _ ->
            localControls.value =
                localControls.value.copy(
                    isAnalyzingPhoto = false,
                    statusBanner = scanStr(container, R.string.scan_banner_storage_error),
                )
        }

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
                val settings = preferencesRepository.settings.first()
                if (!savedStateHandle.contains(ScanSavedKeys.KEY_SCAN_MODE)) {
                    localControls.value = localControls.value.copy(scanMode = settings.defaultScanMode)
                }
                profileRepository.ensureDefaultProfile()
                cachedMatcher = catalogRepository.ensureSeededAndGetMatcher()
                if (!hasExplicitAnalysisRequest && activeSession.latestAnalysis.value == null) {
                    val customRaw = savedStateHandle.get<String>(ScanSavedKeys.KEY_CUSTOM_RAW)
                    val savedBarcode = savedStateHandle.get<String>(ScanSavedKeys.KEY_CUSTOM_BARCODE)
                    if (!customRaw.isNullOrBlank() || !savedBarcode.isNullOrBlank()) {
                        val source =
                            savedStateHandle.get<String>(ScanSavedKeys.KEY_CUSTOM_SOURCE)
                                ?: scanStr(container, R.string.scan_source_restored_label)
                        val productName = savedStateHandle.get<String>(ScanSavedKeys.KEY_CUSTOM_PRODUCT)
                        val tokens = decodeSavedTokens(savedStateHandle.get<String>(ScanSavedKeys.KEY_CUSTOM_TOKENS))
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
                            preserveMode = savedStateHandle.contains(ScanSavedKeys.KEY_SCAN_MODE) ||
                                settings.defaultScanMode != ScanMode.FOOD,
                        )
                    }
                } else {
                    localControls.value =
                        restoreHighlightSelection(
                            savedStateHandle,
                            localControls.value,
                            activeSession.latestAnalysis.value,
                        )
                }
            }
    }

    override fun onCleared() {
        latestLiveFrame = null
        super.onCleared()
    }

    fun dispatch(action: ScanAction) {
        when (action) {
            is ScanAction.SetMode -> handleSetMode(action.mode)
            is ScanAction.LaunchLiveMode -> {
                hasExplicitAnalysisRequest = true
                activeAnalysisJob?.cancel()
                latestLiveFrame = null
                savedStateHandle[ScanSavedKeys.KEY_SCAN_MODE] = action.mode.name
                savedStateHandle[ScanSavedKeys.KEY_USE_DEMO] = false
                savedStateHandle[ScanSavedKeys.KEY_SELECTED_HIGHLIGHT_ID] = null
                localControls.value =
                    localControls.value.copy(
                        scanMode = action.mode,
                        useDemoBench = false,
                        isFrozen = false,
                        frozenFrame = null,
                        selectedHighlight = null,
                    )
                localControls.value =
                    clearDemoStateForLiveCamera(
                        activeSession,
                        savedStateHandle,
                        localControls.value,
                    )
            }
            ScanAction.UnlockProPreview -> {
                viewModelScope.launch {
                    entitlementRepository.setPreviewTier(AppTier.PRO)
                    localControls.value =
                        localControls.value.copy(
                            statusBanner = scanStr(container, R.string.scan_banner_pro_unlocked),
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
                latestLiveFrame = null
                savedStateHandle[ScanSavedKeys.KEY_USE_DEMO] = true
                localControls.value =
                    localControls.value.copy(
                        cameraUnavailable = true,
                        useDemoBench = true,
                        isFrozen = false,
                        frozenFrame = null,
                    )
            }
            ScanAction.PrepareLiveCamera -> {
                latestLiveFrame = null
                localControls.value =
                    clearDemoStateForLiveCamera(
                        activeSession,
                        savedStateHandle,
                        localControls.value,
                    )
            }
            is ScanAction.SetUseDemoBench -> handleUseDemoBench(action.enabled)
            is ScanAction.SelectHighlight -> {
                savedStateHandle[ScanSavedKeys.KEY_SELECTED_HIGHLIGHT_ID] = action.highlight?.id
                localControls.value = localControls.value.copy(selectedHighlight = action.highlight)
            }
            is ScanAction.SetShowStructuredSheet -> {
                savedStateHandle[ScanSavedKeys.KEY_SHOW_SHEET] = action.show
                localControls.value = localControls.value.copy(showStructuredSheet = action.show)
            }
            ScanAction.ClearStatusBanner ->
                localControls.value = localControls.value.copy(statusBanner = null)
            else -> dispatchAnalysisOrSaveAction(action)
        }
    }

    private fun handleUseDemoBench(enabled: Boolean) {
        if (enabled) latestLiveFrame = null
        savedStateHandle[ScanSavedKeys.KEY_USE_DEMO] = enabled
        localControls.value =
            localControls.value.copy(
                useDemoBench = enabled,
                isFrozen = if (enabled) false else localControls.value.isFrozen,
                frozenFrame = if (enabled) null else localControls.value.frozenFrame,
            )
        if (!enabled) {
            latestLiveFrame = null
            localControls.value =
                clearDemoStateForLiveCamera(
                    activeSession,
                    savedStateHandle,
                    localControls.value,
                )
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
                    localControls.value =
                        localControls.value.copy(statusBanner = scanStr(container, R.string.scan_banner_pinned_a))
                }
            ScanAction.PinShelfB ->
                activeSession.latestAnalysis.value?.let {
                    activeSession.assignShelfB(it)
                    localControls.value =
                        localControls.value.copy(statusBanner = scanStr(container, R.string.scan_banner_pinned_b))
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
                    viewModelScope.launch(storageErrorHandler) {
                        val msg =
                            saveScanHelper(
                                context = container.localizedContext(),
                                repository = scanHistoryRepository,
                                analysis = current,
                                action = action,
                            )
                        localControls.value = localControls.value.copy(statusBanner = msg)
                    }
                }
            is ScanAction.SaveBarcode ->
                activeSession.latestAnalysis.value?.let { current ->
                    viewModelScope.launch(storageErrorHandler) {
                        scanHistoryRepository.rememberBarcode(
                            action.barcode,
                            action.productName,
                            action.brand,
                            current,
                        )
                        localControls.value =
                            localControls.value.copy(
                                statusBanner =
                                scanStr(container, R.string.scan_banner_saved_barcode, action.barcode),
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
            runCatching { ImageBitmapUtils.createPreviewThumbnail(bitmap, maxDim = 1080)?.asImageBitmap() }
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
        hasExplicitAnalysisRequest = true
        activeAnalysisJob?.cancel()
        activeAnalysisJob =
            viewModelScope.launch {
                savedStateHandle[ScanSavedKeys.KEY_USE_DEMO] = true
                savedStateHandle[ScanSavedKeys.KEY_ACTIVE_SAMPLE] = null
                localControls.value =
                    localControls.value.copy(
                        isAnalyzingPhoto = true,
                        useDemoBench = true,
                        activeSampleId = null,
                        statusBanner = scanStr(container, R.string.scan_banner_scanning_photo),
                    )
                var bitmap: Bitmap? = null
                var thumbBitmap: Bitmap? = null
                val banner =
                    try {
                        syncDefaultScanModeIfUnset(savedStateHandle, preferencesRepository, localControls)
                        bitmap = ImageBitmapUtils.decodeUprightBitmapFromUri(appContext, uri)
                        if (bitmap == null) {
                            scanStr(container, R.string.scan_banner_decode_failed)
                        } else {
                            thumbBitmap = ImageBitmapUtils.createPreviewThumbnail(bitmap)
                            val thumb = thumbBitmap?.asImageBitmap()
                            val vision = visionEngine.analyzeBitmap(bitmap)
                            val known = vision.barcode?.let { scanHistoryRepository.lookupBarcode(it) }
                            val text = vision.rawText.ifBlank { known?.lastRawIngredients.orEmpty() }
                            if (text.isBlank() && vision.barcode.isNullOrBlank()) {
                                activeSession.setPreviewImage(thumb)
                                scanStr(container, R.string.scan_banner_no_text_found)
                            } else {
                                val meta =
                                    ScanMetadata(
                                        detectedBarcode = vision.barcode,
                                        knownBarcodeProductName = known?.productName,
                                        ocrEngineLabel = vision.ocrEngineName,
                                    )
                                reAnalyzeText(
                                    AnalysisRequest(
                                        text,
                                        vision.tokens,
                                        meta,
                                        previewImage = thumb,
                                        allowAutoSave = true,
                                    ),
                                )?.let { persistRestorableAnalysis(savedStateHandle, it) }
                                scanStr(container, R.string.scan_banner_scanned_photo, vision.ocrEngineName)
                            }
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: IOException) {
                        scanStr(container, R.string.scan_banner_read_failed)
                    } catch (_: OutOfMemoryError) {
                        scanStr(container, R.string.scan_banner_oom)
                    } catch (_: SecurityException) {
                        scanStr(container, R.string.scan_banner_perm_expired)
                    } catch (_: RuntimeException) {
                        scanStr(container, R.string.scan_banner_analyze_failed)
                    } finally {
                        if (bitmap != null && bitmap !== thumbBitmap) bitmap.recycle()
                    }
                localControls.value = localControls.value.copy(isAnalyzingPhoto = false, statusBanner = banner)
            }
    }

    private fun handleSetMode(mode: ScanMode) {
        hasExplicitAnalysisRequest = true
        savedStateHandle[ScanSavedKeys.KEY_SCAN_MODE] = mode.name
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
                if (updated != null && current.ocrEngineLabel != ScanSavedKeys.DEMO_ENGINE_LABEL) {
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
        savedStateHandle[ScanSavedKeys.KEY_SCAN_MODE] = effectiveMode.name
        savedStateHandle[ScanSavedKeys.KEY_USE_DEMO] = nextUseDemo
        savedStateHandle[ScanSavedKeys.KEY_ACTIVE_SAMPLE] = sample.id
        clearRestorableCustomState(savedStateHandle)
        val sampleTitle = scanStr(container, sample.titleRes)
        localControls.value =
            localControls.value.copy(
                scanMode = effectiveMode,
                useDemoBench = nextUseDemo,
                activeSampleId = sample.id,
                statusBanner =
                if (keepLiveCamera) {
                    null
                } else {
                    scanStr(container, R.string.scan_banner_loaded_sample, sampleTitle)
                },
            )
        val knownName = sample.barcode?.let { scanHistoryRepository.lookupBarcode(it)?.productName }
        reAnalyzeText(
            AnalysisRequest(
                rawText = sample.rawText,
                tokens = sample.simulatedTokens,
                metadata =
                ScanMetadata(
                    detectedBarcode = sample.barcode,
                    knownBarcodeProductName = knownName ?: sampleTitle,
                    ocrEngineLabel = ScanSavedKeys.DEMO_ENGINE_LABEL,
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
        val effectiveSource = sourceLabel.ifBlank { scanStr(container, R.string.scan_source_pasted_label) }
        val clamped = rawText.take(MAX_LABEL_TEXT_CHARS)
        savedStateHandle[ScanSavedKeys.KEY_USE_DEMO] = true
        savedStateHandle[ScanSavedKeys.KEY_ACTIVE_SAMPLE] = null
        activeAnalysisJob?.cancel()
        activeAnalysisJob =
            viewModelScope.launch(storageErrorHandler) {
                syncDefaultScanModeIfUnset(savedStateHandle, preferencesRepository, localControls)
                localControls.value =
                    localControls.value.copy(
                        useDemoBench = true,
                        activeSampleId = null,
                        statusBanner = scanStr(container, R.string.scan_banner_analyzed_source, effectiveSource),
                    )
                val result =
                    reAnalyzeText(
                        AnalysisRequest(
                            rawText = clamped,
                            metadata = ScanMetadata(ocrEngineLabel = effectiveSource),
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
        localControls.value = restoreHighlightSelection(savedStateHandle, localControls.value, result)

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
    }
}

private suspend fun syncDefaultScanModeIfUnset(
    savedStateHandle: SavedStateHandle,
    preferencesRepository: io.appfactory.labelray.data.preferences.LabelRayPreferencesRepository,
    localControls: MutableStateFlow<LocalScanControls>,
) {
    if (!savedStateHandle.contains(ScanSavedKeys.KEY_SCAN_MODE)) {
        val defaultMode = preferencesRepository.settings.first().defaultScanMode
        savedStateHandle[ScanSavedKeys.KEY_SCAN_MODE] = defaultMode.name
        localControls.value = localControls.value.copy(scanMode = defaultMode)
    }
}

private fun scanStr(
    container: AppContainer,
    @StringRes resId: Int,
    vararg args: Any,
): String {
    val ctx = container.localizedContext()
    return if (args.isEmpty()) ctx.getString(resId) else ctx.getString(resId, *args)
}
