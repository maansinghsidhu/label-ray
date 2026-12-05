package io.appfactory.labelray.data.repository

import io.appfactory.labelray.data.local.BarcodeMemoryDao
import io.appfactory.labelray.data.local.BarcodeMemoryEntity
import io.appfactory.labelray.data.local.SavedScanDao
import io.appfactory.labelray.data.local.SavedScanEntity
import io.appfactory.labelray.domain.model.BarcodeMemoryRecord
import io.appfactory.labelray.domain.model.IngredientSeverity
import io.appfactory.labelray.domain.model.LabelScanAnalysis
import io.appfactory.labelray.domain.model.OverallVerdict
import io.appfactory.labelray.domain.model.SavedScanRecord
import io.appfactory.labelray.domain.model.ScanMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class ScanHistoryRepository(
    internal val scanDao: SavedScanDao,
    internal val barcodeDao: BarcodeMemoryDao,
) {
    fun observeSavedScans(): Flow<List<SavedScanRecord>> = scanDao.observeAll().map { entities ->
        entities.map { it.toDomain() }
    }

    fun observePantryAudit(): Flow<List<SavedScanRecord>> = scanDao.observePantryAudit().map { entities ->
        entities.map { it.toDomain() }
    }

    fun observeBarcodeMemory(): Flow<List<BarcodeMemoryRecord>> = barcodeDao.observeAll().map { entities ->
        entities.map { it.toDomain() }
    }

    suspend fun saveScan(
        analysis: LabelScanAnalysis,
        productName: String,
        addToPantryAudit: Boolean = false,
    ): Long = withContext(Dispatchers.IO) {
        val cleanTitle =
            productName
                .trim()
                .ifEmpty {
                    analysis.structuredFields.productTitleGuess
                        ?: analysis.knownBarcodeProductName
                        ?: "Scanned Product"
                }.take(MAX_PRODUCT_NAME_LENGTH)
        val cleanBarcode = analysis.detectedBarcode?.trim()?.take(MAX_BARCODE_LENGTH)?.ifEmpty { null }
        val cleanRawText = analysis.rawText.take(MAX_RAW_TEXT_LENGTH)
        val flagSummary =
            analysis.highlights
                .filter { it.severity != IngredientSeverity.SAFE }
                .take(5)
                .joinToString("; ") { "${it.severity.name}: ${it.canonicalName}" }
                .take(MAX_SUMMARY_LENGTH)

        val id =
            scanDao.insert(
                SavedScanEntity(
                    productName = cleanTitle,
                    barcode = cleanBarcode,
                    scanMode = analysis.scanMode.name,
                    overallVerdict = analysis.overallVerdict.name,
                    avoidCount = analysis.avoidCount.coerceAtLeast(0),
                    ambiguousCount = analysis.ambiguousCount.coerceAtLeast(0),
                    safeCount = analysis.safeCount.coerceAtLeast(0),
                    rawText = cleanRawText,
                    summaryNotes = flagSummary,
                    isInPantryAudit = addToPantryAudit,
                    createdAtEpochMs = System.currentTimeMillis(),
                ),
            )

        if (!cleanBarcode.isNullOrBlank()) {
            barcodeDao.upsert(
                BarcodeMemoryEntity(
                    barcode = cleanBarcode,
                    productName = cleanTitle,
                    brand = "",
                    scanMode = analysis.scanMode.name,
                    lastRawIngredients = cleanRawText,
                    lastVerdict = analysis.overallVerdict.name,
                    updatedAtEpochMs = System.currentTimeMillis(),
                ),
            )
        }
        id
    }

    suspend fun togglePantryAudit(
        scanId: Long,
        inAudit: Boolean,
    ) {
        withContext(Dispatchers.IO) {
            scanDao.setInPantryAudit(scanId, inAudit)
        }
    }

    suspend fun deleteScan(scanId: Long) {
        withContext(Dispatchers.IO) {
            scanDao.deleteById(scanId)
        }
    }

    suspend fun rememberBarcode(
        barcode: String,
        productName: String,
        brand: String,
        analysis: LabelScanAnalysis,
    ) {
        withContext(Dispatchers.IO) {
            val cleanCode = barcode.trim().take(MAX_BARCODE_LENGTH)
            if (cleanCode.isEmpty()) return@withContext
            barcodeDao.upsert(
                BarcodeMemoryEntity(
                    barcode = cleanCode,
                    productName = productName.trim().ifEmpty { "Saved Item $cleanCode" }.take(MAX_PRODUCT_NAME_LENGTH),
                    brand = brand.trim().take(MAX_BRAND_LENGTH),
                    scanMode = analysis.scanMode.name,
                    lastRawIngredients = analysis.rawText.take(MAX_RAW_TEXT_LENGTH),
                    lastVerdict = analysis.overallVerdict.name,
                    updatedAtEpochMs = System.currentTimeMillis(),
                ),
            )
        }
    }

    suspend fun restoreBackup(
        scans: List<SavedScanRecord>,
        barcodes: List<BarcodeMemoryRecord>,
    ): Pair<Int, Int> = withContext(Dispatchers.IO) {
        val existingScans =
            scanDao
                .getAllOnce()
                .map { ScanDedupKey(it.productName, it.barcode, it.createdAtEpochMs, it.rawText) }
                .toHashSet()
        var insertedScans = 0
        for (record in scans) {
            val entity = record.toSanitizedEntity()
            val key = ScanDedupKey(entity.productName, entity.barcode, entity.createdAtEpochMs, entity.rawText)
            if (existingScans.add(key)) {
                scanDao.insert(entity)
                insertedScans++
            }
        }
        var restoredBarcodes = 0
        for (record in barcodes) {
            val cleanCode = record.barcode.trim().take(MAX_BARCODE_LENGTH)
            if (cleanCode.isEmpty()) continue
            val cleanName =
                record.productName
                    .trim()
                    .ifEmpty { "Saved Item $cleanCode" }
                    .take(MAX_PRODUCT_NAME_LENGTH)
            barcodeDao.upsert(
                BarcodeMemoryEntity(
                    barcode = cleanCode,
                    productName = cleanName,
                    brand = record.brand.trim().take(MAX_BRAND_LENGTH),
                    scanMode = record.scanMode.name,
                    lastRawIngredients = record.lastRawIngredients.take(MAX_RAW_TEXT_LENGTH),
                    lastVerdict = record.lastVerdict.name,
                    updatedAtEpochMs = record.updatedAtEpochMs.coerceAtLeast(0L),
                ),
            )
            restoredBarcodes++
        }
        insertedScans to restoredBarcodes
    }

    private data class ScanDedupKey(
        val productName: String,
        val barcode: String?,
        val createdAtEpochMs: Long,
        val rawText: String,
    )

    private companion object {
        const val MAX_PRODUCT_NAME_LENGTH = 120
        const val MAX_BRAND_LENGTH = 80
        const val MAX_BARCODE_LENGTH = 64
        const val MAX_RAW_TEXT_LENGTH = 32_768
        const val MAX_SUMMARY_LENGTH = 1_000
    }

    suspend fun lookupBarcode(barcode: String): BarcodeMemoryRecord? = withContext(Dispatchers.IO) {
        barcodeDao.findByBarcode(barcode.trim())?.toDomain()
    }

    suspend fun deleteBarcode(barcode: String) {
        withContext(Dispatchers.IO) {
            barcodeDao.deleteByBarcode(barcode)
        }
    }
}

internal suspend fun ScanHistoryRepository.getSavedScansOnce(): List<SavedScanRecord> {
    val rows = withContext(Dispatchers.IO) { scanDao.getAllOnce() }
    return rows.map { it.toDomain() }
}

internal suspend fun ScanHistoryRepository.getBarcodeMemoryOnce(): List<BarcodeMemoryRecord> {
    val rows = withContext(Dispatchers.IO) { barcodeDao.getAllOnce() }
    return rows.map { it.toDomain() }
}

internal suspend fun ScanHistoryRepository.insertScanRecord(record: SavedScanRecord): Long {
    val entity = record.toSanitizedEntity()
    return withContext(Dispatchers.IO) { scanDao.insert(entity) }
}

internal fun SavedScanRecord.toSanitizedEntity(): SavedScanEntity = SavedScanEntity(
    productName = productName.trim().ifEmpty { "Saved Label" }.take(120),
    barcode = barcode?.trim()?.take(64)?.takeIf { it.isNotEmpty() },
    scanMode = scanMode.name,
    overallVerdict = overallVerdict.name,
    avoidCount = avoidCount.coerceAtLeast(0),
    ambiguousCount = ambiguousCount.coerceAtLeast(0),
    safeCount = safeCount.coerceAtLeast(0),
    rawText = rawText.take(32_768),
    summaryNotes = summaryNotes.take(1_000),
    isInPantryAudit = isInPantryAudit,
    createdAtEpochMs = createdAtEpochMs.coerceAtLeast(0L),
)

internal suspend fun ScanHistoryRepository.upsertBarcodeRecord(record: BarcodeMemoryRecord) {
    withContext(Dispatchers.IO) {
        val cleanCode = record.barcode.trim()
        if (cleanCode.isEmpty()) return@withContext
        barcodeDao.upsert(
            BarcodeMemoryEntity(
                barcode = cleanCode.take(64),
                productName = record.productName.trim().ifEmpty { "Saved Item $cleanCode" }.take(120),
                brand = record.brand.trim().take(80),
                scanMode = record.scanMode.name,
                lastRawIngredients = record.lastRawIngredients.take(32_768),
                lastVerdict = record.lastVerdict.name,
                updatedAtEpochMs = record.updatedAtEpochMs.coerceAtLeast(0L),
            ),
        )
    }
}

internal suspend fun ScanHistoryRepository.clearAllCachedScans() {
    withContext(Dispatchers.IO) { scanDao.deleteAll() }
}

private fun SavedScanEntity.toDomain(): SavedScanRecord = SavedScanRecord(
    id = id,
    productName = productName,
    barcode = barcode,
    scanMode = runCatching { ScanMode.valueOf(scanMode) }.getOrDefault(ScanMode.FOOD),
    overallVerdict = runCatching { OverallVerdict.valueOf(overallVerdict) }.getOrDefault(OverallVerdict.NEUTRAL),
    avoidCount = avoidCount,
    ambiguousCount = ambiguousCount,
    safeCount = safeCount,
    rawText = rawText,
    summaryNotes = summaryNotes,
    isInPantryAudit = isInPantryAudit,
    createdAtEpochMs = createdAtEpochMs,
)

private fun BarcodeMemoryEntity.toDomain(): BarcodeMemoryRecord = BarcodeMemoryRecord(
    barcode = barcode,
    productName = productName,
    brand = brand,
    scanMode = runCatching { ScanMode.valueOf(scanMode) }.getOrDefault(ScanMode.FOOD),
    lastRawIngredients = lastRawIngredients,
    lastVerdict = runCatching { OverallVerdict.valueOf(lastVerdict) }.getOrDefault(OverallVerdict.NEUTRAL),
    updatedAtEpochMs = updatedAtEpochMs,
)
