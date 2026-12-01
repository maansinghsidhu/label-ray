package io.appfactory.labelray.domain.export

import io.appfactory.labelray.domain.model.BarcodeMemoryRecord
import io.appfactory.labelray.domain.model.DietaryPreset
import io.appfactory.labelray.domain.model.FamilyMemberProfile
import io.appfactory.labelray.domain.model.OverallVerdict
import io.appfactory.labelray.domain.model.SavedScanRecord
import io.appfactory.labelray.domain.model.ScanMode
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class BackupProfileDto(
    val name: String,
    val avatarColorHex: String = "#15803D",
    val presets: List<String> = emptyList(),
    val customAvoidTerms: List<String> = emptyList(),
    val isActive: Boolean = true,
)

@Serializable
data class BackupScanDto(
    val productName: String,
    val barcode: String? = null,
    val scanMode: String = ScanMode.FOOD.name,
    val overallVerdict: String = OverallVerdict.NEUTRAL.name,
    val avoidCount: Int = 0,
    val ambiguousCount: Int = 0,
    val safeCount: Int = 0,
    val rawText: String = "",
    val summaryNotes: String = "",
    val isInPantryAudit: Boolean = false,
    val createdAtEpochMs: Long = 0L,
)

@Serializable
data class BackupBarcodeDto(
    val barcode: String,
    val productName: String,
    val brand: String = "",
    val scanMode: String = ScanMode.FOOD.name,
    val lastRawIngredients: String = "",
    val lastVerdict: String = OverallVerdict.NEUTRAL.name,
    val updatedAtEpochMs: Long = 0L,
)

@Serializable
data class LabelRayBackupSnapshot(
    val schemaVersion: Int = 1,
    val exportedAtEpochMs: Long = System.currentTimeMillis(),
    val profiles: List<BackupProfileDto> = emptyList(),
    val savedScans: List<BackupScanDto> = emptyList(),
    val barcodeMemory: List<BackupBarcodeDto> = emptyList(),
)

data class ParsedBackupPayload(
    val profiles: List<FamilyMemberProfile>,
    val scans: List<SavedScanRecord>,
    val barcodes: List<BarcodeMemoryRecord>,
)

object LabelRayBackupExporter {
    private val json =
        Json {
            prettyPrint = true
            ignoreUnknownKeys = true
        }

    fun encodeSnapshot(
        profiles: List<FamilyMemberProfile>,
        scans: List<SavedScanRecord>,
        barcodes: List<BarcodeMemoryRecord>,
    ): String {
        val snapshot =
            LabelRayBackupSnapshot(
                schemaVersion = 1,
                exportedAtEpochMs = System.currentTimeMillis(),
                profiles =
                profiles.map { profile ->
                    BackupProfileDto(
                        name = profile.name,
                        avatarColorHex = profile.avatarColorHex,
                        presets = profile.presets.map { it.id },
                        customAvoidTerms = profile.customAvoidTerms,
                        isActive = profile.isActive,
                    )
                },
                savedScans =
                scans.take(500).map { scan ->
                    BackupScanDto(
                        productName = scan.productName,
                        barcode = scan.barcode,
                        scanMode = scan.scanMode.name,
                        overallVerdict = scan.overallVerdict.name,
                        avoidCount = scan.avoidCount,
                        ambiguousCount = scan.ambiguousCount,
                        safeCount = scan.safeCount,
                        rawText = scan.rawText,
                        summaryNotes = scan.summaryNotes,
                        isInPantryAudit = scan.isInPantryAudit,
                        createdAtEpochMs = scan.createdAtEpochMs,
                    )
                },
                barcodeMemory =
                barcodes.take(500).map { item ->
                    BackupBarcodeDto(
                        barcode = item.barcode,
                        productName = item.productName,
                        brand = item.brand,
                        scanMode = item.scanMode.name,
                        lastRawIngredients = item.lastRawIngredients,
                        lastVerdict = item.lastVerdict.name,
                        updatedAtEpochMs = item.updatedAtEpochMs,
                    )
                },
            )
        return json.encodeToString(snapshot)
    }

    fun decodeSnapshot(rawJson: String): Result<ParsedBackupPayload> {
        if (rawJson.isBlank() || rawJson.length > MAX_BACKUP_CHARS) {
            return Result.failure(IllegalArgumentException("Backup file is empty or exceeds size limit."))
        }
        return runCatching {
            val decoded = json.decodeFromString<LabelRayBackupSnapshot>(rawJson)
            val profiles =
                decoded.profiles.take(50).map { dto ->
                    FamilyMemberProfile(
                        name = dto.name,
                        avatarColorHex = dto.avatarColorHex,
                        presets =
                        dto.presets
                            .mapNotNull { id -> runCatching { DietaryPreset.valueOf(id) }.getOrNull() }
                            .toSet(),
                        customAvoidTerms = dto.customAvoidTerms,
                        isActive = dto.isActive,
                    )
                }
            val scans =
                decoded.savedScans.take(500).map { dto ->
                    SavedScanRecord(
                        productName = dto.productName,
                        barcode = dto.barcode,
                        scanMode = runCatching { ScanMode.valueOf(dto.scanMode) }.getOrDefault(ScanMode.FOOD),
                        overallVerdict =
                        runCatching { OverallVerdict.valueOf(dto.overallVerdict) }
                            .getOrDefault(OverallVerdict.NEUTRAL),
                        avoidCount = dto.avoidCount,
                        ambiguousCount = dto.ambiguousCount,
                        safeCount = dto.safeCount,
                        rawText = dto.rawText,
                        summaryNotes = dto.summaryNotes,
                        isInPantryAudit = dto.isInPantryAudit,
                        createdAtEpochMs = dto.createdAtEpochMs,
                    )
                }
            val barcodes =
                decoded.barcodeMemory.take(500).map { dto ->
                    BarcodeMemoryRecord(
                        barcode = dto.barcode,
                        productName = dto.productName,
                        brand = dto.brand,
                        scanMode = runCatching { ScanMode.valueOf(dto.scanMode) }.getOrDefault(ScanMode.FOOD),
                        lastRawIngredients = dto.lastRawIngredients,
                        lastVerdict =
                        runCatching { OverallVerdict.valueOf(dto.lastVerdict) }
                            .getOrDefault(OverallVerdict.NEUTRAL),
                        updatedAtEpochMs = dto.updatedAtEpochMs,
                    )
                }
            ParsedBackupPayload(profiles = profiles, scans = scans, barcodes = barcodes)
        }
    }

    private const val MAX_BACKUP_CHARS = 2 * 1024 * 1024
}
