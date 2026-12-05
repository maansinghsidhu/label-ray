package io.appfactory.labelray.ui.screens.scan

import android.content.Context
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.SavedStateHandle
import io.appfactory.labelray.R
import io.appfactory.labelray.data.repository.ScanHistoryRepository
import io.appfactory.labelray.domain.model.DemoLabelBenchSamples
import io.appfactory.labelray.domain.model.LabelScanAnalysis
import io.appfactory.labelray.domain.model.MatchedIngredientHighlight
import io.appfactory.labelray.domain.model.OcrTokenBox
import io.appfactory.labelray.domain.model.ScanMode
import io.appfactory.labelray.domain.session.ActiveLabelSession
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

internal object ScanSavedKeys {
    const val MAX_SAVED_STATE_TEXT: Int = 8_192
    const val MAX_SAVED_TOKENS: Int = 32
    const val DEMO_ENGINE_LABEL: String = "Demo Bench AR"
    const val KEY_SCAN_MODE = "scan_mode"
    const val KEY_USE_DEMO = "scan_use_demo_bench"
    const val KEY_ACTIVE_SAMPLE = "scan_active_sample_id"
    const val KEY_SHOW_SHEET = "scan_show_structured_sheet"
    const val KEY_CUSTOM_RAW = "scan_custom_raw_text"
    const val KEY_CUSTOM_SOURCE = "scan_custom_source_label"
    const val KEY_CUSTOM_BARCODE = "scan_custom_barcode"
    const val KEY_CUSTOM_PRODUCT = "scan_custom_product"
    const val KEY_CUSTOM_TOKENS = "scan_custom_tokens"
    const val KEY_SELECTED_HIGHLIGHT_ID = "scan_selected_highlight_id"
}

internal data class LocalScanControls(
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

internal fun restoreScanControls(handle: SavedStateHandle): LocalScanControls {
    val mode =
        runCatching {
            ScanMode.valueOf(handle.get<String>(ScanSavedKeys.KEY_SCAN_MODE).orEmpty())
        }.getOrDefault(ScanMode.FOOD)
    val useDemo = handle.get<Boolean>(ScanSavedKeys.KEY_USE_DEMO) ?: false
    val activeSample =
        if (handle.contains(ScanSavedKeys.KEY_ACTIVE_SAMPLE)) {
            handle.get<String>(ScanSavedKeys.KEY_ACTIVE_SAMPLE)
        } else {
            DemoLabelBenchSamples.samples.first().id
        }
    val showSheet = handle.get<Boolean>(ScanSavedKeys.KEY_SHOW_SHEET) ?: false
    return LocalScanControls(
        scanMode = mode,
        useDemoBench = useDemo,
        activeSampleId = activeSample,
        showStructuredSheet = showSheet,
    )
}

internal fun persistRestorableAnalysis(
    handle: SavedStateHandle,
    analysis: LabelScanAnalysis,
) {
    handle[ScanSavedKeys.KEY_CUSTOM_RAW] = analysis.rawText.take(ScanSavedKeys.MAX_SAVED_STATE_TEXT)
    handle[ScanSavedKeys.KEY_CUSTOM_SOURCE] = analysis.ocrEngineLabel
    handle[ScanSavedKeys.KEY_CUSTOM_BARCODE] = analysis.detectedBarcode
    handle[ScanSavedKeys.KEY_CUSTOM_PRODUCT] = analysis.knownBarcodeProductName
    val compactTokens = analysis.ocrTokens.take(ScanSavedKeys.MAX_SAVED_TOKENS)
    handle[ScanSavedKeys.KEY_CUSTOM_TOKENS] =
        if (compactTokens.isEmpty()) {
            null
        } else {
            runCatching { Json.encodeToString(compactTokens) }.getOrNull()
        }
}

internal fun clearRestorableCustomState(handle: SavedStateHandle) {
    handle[ScanSavedKeys.KEY_CUSTOM_RAW] = null
    handle[ScanSavedKeys.KEY_CUSTOM_SOURCE] = null
    handle[ScanSavedKeys.KEY_CUSTOM_BARCODE] = null
    handle[ScanSavedKeys.KEY_CUSTOM_PRODUCT] = null
    handle[ScanSavedKeys.KEY_CUSTOM_TOKENS] = null
}

internal fun decodeSavedTokens(encoded: String?): List<OcrTokenBox> {
    if (encoded.isNullOrBlank()) return emptyList()
    return runCatching { Json.decodeFromString<List<OcrTokenBox>>(encoded) }.getOrDefault(emptyList())
}

internal fun restoreHighlightSelection(
    savedStateHandle: SavedStateHandle,
    current: LocalScanControls,
    analysis: LabelScanAnalysis?,
): LocalScanControls {
    val savedId = savedStateHandle.get<String>(ScanSavedKeys.KEY_SELECTED_HIGHLIGHT_ID) ?: return current
    val matched = analysis?.highlights?.firstOrNull { it.id == savedId }
    return if (matched != null && current.selectedHighlight?.id != matched.id) {
        current.copy(selectedHighlight = matched)
    } else {
        current
    }
}

internal fun clearDemoStateForLiveCamera(
    activeSession: ActiveLabelSession,
    savedStateHandle: SavedStateHandle,
    current: LocalScanControls,
): LocalScanControls {
    if (activeSession.latestAnalysis.value?.ocrEngineLabel != ScanSavedKeys.DEMO_ENGINE_LABEL) {
        return current
    }
    activeSession.clearLatest()
    savedStateHandle[ScanSavedKeys.KEY_SHOW_SHEET] = false
    savedStateHandle[ScanSavedKeys.KEY_SELECTED_HIGHLIGHT_ID] = null
    return current.copy(
        isFrozen = false,
        frozenFrame = null,
        selectedHighlight = null,
        showStructuredSheet = false,
    )
}

internal fun toggleFrozenControls(
    current: LocalScanControls,
    latestLiveFrame: ImageBitmap?,
): LocalScanControls {
    val nextFrozen = !current.isFrozen
    val nextFrame = if (nextFrozen) current.frozenFrame ?: latestLiveFrame else null
    return current.copy(isFrozen = nextFrozen, frozenFrame = nextFrame)
}

internal fun captureFrozenControls(
    current: LocalScanControls,
    bitmap: ImageBitmap?,
): LocalScanControls = if (current.isFrozen && bitmap != null) {
    current.copy(frozenFrame = bitmap)
} else {
    current
}

internal suspend fun maybeAutoSaveResult(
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

internal suspend fun saveScanHelper(
    context: Context,
    repository: ScanHistoryRepository,
    analysis: LabelScanAnalysis,
    action: ScanAction.SaveScan,
): String {
    repository.saveScan(analysis, action.productName, action.addToPantryAudit)
    return if (action.addToPantryAudit) {
        context.getString(R.string.scan_banner_saved_audit)
    } else {
        context.getString(R.string.scan_banner_saved_history)
    }
}
