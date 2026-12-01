package io.appfactory.labelray.domain.session

import androidx.compose.ui.graphics.ImageBitmap
import io.appfactory.labelray.domain.model.LabelScanAnalysis
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Shared in-memory session state linking the live Scanner HUD and the Shelf A/B Compare Lab.
 */
class ActiveLabelSession {
    private val _latestAnalysis = MutableStateFlow<LabelScanAnalysis?>(null)
    val latestAnalysis: StateFlow<LabelScanAnalysis?> = _latestAnalysis.asStateFlow()

    private val _previewImage = MutableStateFlow<ImageBitmap?>(null)
    val previewImage: StateFlow<ImageBitmap?> = _previewImage.asStateFlow()

    private val _shelfLeft = MutableStateFlow<LabelScanAnalysis?>(null)
    val shelfLeft: StateFlow<LabelScanAnalysis?> = _shelfLeft.asStateFlow()

    private val _shelfRight = MutableStateFlow<LabelScanAnalysis?>(null)
    val shelfRight: StateFlow<LabelScanAnalysis?> = _shelfRight.asStateFlow()

    fun publishLatest(
        analysis: LabelScanAnalysis,
        previewImage: ImageBitmap? = _previewImage.value,
    ) {
        _latestAnalysis.value = analysis
        _previewImage.value = previewImage
    }

    fun setPreviewImage(image: ImageBitmap?) {
        _previewImage.value = image
    }

    fun clearLatest() {
        _latestAnalysis.value = null
        _previewImage.value = null
    }

    fun assignShelfA(analysis: LabelScanAnalysis) {
        _shelfLeft.value = analysis
    }

    fun assignShelfB(analysis: LabelScanAnalysis) {
        _shelfRight.value = analysis
    }

    fun swapShelves() {
        val prevLeft = _shelfLeft.value
        _shelfLeft.value = _shelfRight.value
        _shelfRight.value = prevLeft
    }

    fun clearShelves() {
        _shelfLeft.value = null
        _shelfRight.value = null
    }
}
