package io.appfactory.labelray.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "ingredient_entries",
    indices = [
        Index(value = ["canonicalName"]),
        Index(value = ["code"]),
        Index(value = ["category"]),
        Index(value = ["domain"]),
    ],
)
data class IngredientEntity(
    @PrimaryKey val id: String,
    val canonicalName: String,
    val code: String?,
    val category: String,
    val domain: String,
    val origin: String,
    val plainEnglishSummary: String,
    val ambiguityNote: String,
    val avoidPresetsCsv: String,
    val ambiguousPresetsCsv: String,
    val synonymsPipe: String,
)

@Entity(tableName = "family_profiles")
data class FamilyProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val avatarColorHex: String,
    val presetsCsv: String,
    val customAvoidCsv: String,
    val isActive: Boolean,
)

@Entity(
    tableName = "saved_scans",
    indices = [Index(value = ["createdAtEpochMs"]), Index(value = ["barcode"])],
)
data class SavedScanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val productName: String,
    val barcode: String?,
    val scanMode: String,
    val overallVerdict: String,
    val avoidCount: Int,
    val ambiguousCount: Int,
    val safeCount: Int,
    val rawText: String,
    val summaryNotes: String,
    val isInPantryAudit: Boolean,
    val createdAtEpochMs: Long,
)

@Entity(tableName = "barcode_memory")
data class BarcodeMemoryEntity(
    @PrimaryKey val barcode: String,
    val productName: String,
    val brand: String,
    val scanMode: String,
    val lastRawIngredients: String,
    val lastVerdict: String,
    val updatedAtEpochMs: Long,
)
