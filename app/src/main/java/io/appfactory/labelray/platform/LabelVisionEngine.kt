package io.appfactory.labelray.platform

import android.graphics.Bitmap
import io.appfactory.labelray.domain.model.OcrTokenBox

data class VisionScanOutput(
    val ocrEngineName: String,
    val rawText: String,
    val tokens: List<OcrTokenBox>,
    val barcode: String? = null,
)

/**
 * Dual-flavor on-device OCR + Barcode decoding contract.
 * - `src/foss/`: Apache-2.0 Tesseract4Android + ZXing (zero Google blobs).
 * - `src/play/`: Bundled Google ML Kit Text Recognition v2 + Barcode Scanning.
 */
interface LabelVisionEngine {
    val engineDisplayName: String

    suspend fun analyzeBitmap(bitmap: Bitmap): VisionScanOutput

    fun close() {}
}
