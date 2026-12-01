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
            productName.trim().ifEmpty {
                analysis.structuredFields.productTitleGuess
                    ?: analysis.knownBarcodeProductName
                    ?: "Scanned Product"
            }
        val flagSummary =
            analysis.highlights
                .filter { it.severity != IngredientSeverity.SAFE }
                .take(5)
                .joinToString("; ") { "${it.severity.name}: ${it.canonicalName}" }

        val id =
            scanDao.insert(
                SavedScanEntity(
                    productName = cleanTitle,
                    barcode = analysis.detectedBarcode,
                    scanMode = analysis.scanMode.name,
                    overallVerdict = analysis.overallVerdict.name,
                    avoidCount = analysis.avoidCount,
                    ambiguousCount = analysis.ambiguousCount,
                    safeCount = analysis.safeCount,
                    rawText = analysis.rawText,
                    summaryNotes = flagSummary,
                    isInPantryAudit = addToPantryAudit,
                    createdAtEpochMs = System.currentTimeMillis(),
                ),
            )

        if (!analysis.detectedBarcode.isNullOrBlank()) {
            barcodeDao.upsert(
                BarcodeMemoryEntity(
                    barcode = analysis.detectedBarcode,
                    productName = cleanTitle,
                    brand = "",
                    scanMode = analysis.scanMode.name,
                    lastRawIngredients = analysis.rawText,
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
            val cleanCode = barcode.trim()
            if (cleanCode.isEmpty()) return@withContext
            barcodeDao.upsert(
                BarcodeMemoryEntity(
                    barcode = cleanCode,
                    productName = productName.trim().ifEmpty { "Saved Item $cleanCode" },
                    brand = brand.trim(),
                    scanMode = analysis.scanMode.name,
                    lastRawIngredients = analysis.rawText,
                    lastVerdict = analysis.overallVerdict.name,
                    updatedAtEpochMs = System.currentTimeMillis(),
                ),
            )
        }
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
    return withContext(Dispatchers.IO) { scanDao.getAllOnce().map { it.toDomain() } }
}

internal suspend fun ScanHistoryRepository.getBarcodeMemoryOnce(): List<BarcodeMemoryRecord> {
    return withContext(Dispatchers.IO) { barcodeDao.getAllOnce().map { it.toDomain() } }
}

internal suspend fun ScanHistoryRepository.insertScanRecord(record: SavedScanRecord): Long {
    return withContext(Dispatchers.IO) {
        scanDao.insert(
            SavedScanEntity(
                productName = record.productName.trim().ifEmpty { "Saved Label" }.take(120),
                barcode = record.barcode?.trim()?.takeIf { it.isNotEmpty() },
                scanMode = record.scanMode.name,
                overallVerdict = record.overallVerdict.name,
                avoidCount = record.avoidCount.coerceAtLeast(0),
                ambiguousCount = record.ambiguousCount.coerceAtLeast(0),
                safeCount = record.safeCount.coerceAtLeast(0),
                rawText = record.rawText.take(32_768),
                summaryNotes = record.summaryNotes.take(1_000),
                isInPantryAudit = record.isInPantryAudit,
                createdAtEpochMs = record.createdAtEpochMs.coerceAtLeast(0L),
            ),
        )
    }
}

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
