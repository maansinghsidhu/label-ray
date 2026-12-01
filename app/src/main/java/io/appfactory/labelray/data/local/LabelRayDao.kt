package io.appfactory.labelray.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface IngredientDao {
    @Query("SELECT COUNT(*) FROM ingredient_entries")
    suspend fun count(): Int

    @Query("SELECT * FROM ingredient_entries ORDER BY canonicalName ASC")
    suspend fun getAll(): List<IngredientEntity>

    @Query("SELECT * FROM ingredient_entries ORDER BY canonicalName ASC LIMIT :limit")
    suspend fun getTop(limit: Int): List<IngredientEntity>

    @Query(
        """
        SELECT * FROM ingredient_entries
        WHERE (
            :categoryFilter IS NULL
            OR :categoryFilter = 'ALL'
            OR (:categoryFilter = 'E_NUMBERS' AND UPPER(COALESCE(code, '')) LIKE 'E%')
            OR (:categoryFilter = 'ALLERGENS' AND category = 'ALLERGEN')
            OR (:categoryFilter = 'COSMETIC' AND (domain = 'COSMETIC' OR category = 'COSMETIC_INCI'))
            OR (:categoryFilter = 'AMBIGUOUS' AND TRIM(ambiguousPresetsCsv) <> '')
            OR :categoryFilter NOT IN ('ALL', 'E_NUMBERS', 'ALLERGENS', 'COSMETIC', 'AMBIGUOUS')
        )
        ORDER BY canonicalName ASC
        LIMIT :limit
        """,
    )
    suspend fun getTopFiltered(
        categoryFilter: String?,
        limit: Int,
    ): List<IngredientEntity>

    @Query(
        """
        SELECT * FROM ingredient_entries
        WHERE (
            canonicalName LIKE '%' || :query || '%' ESCAPE '\'
            OR COALESCE(code, '') LIKE '%' || :query || '%' ESCAPE '\'
            OR synonymsPipe LIKE '%' || :query || '%' ESCAPE '\'
        )
          AND (
            :categoryFilter IS NULL
            OR :categoryFilter = 'ALL'
            OR (:categoryFilter = 'E_NUMBERS' AND UPPER(COALESCE(code, '')) LIKE 'E%')
            OR (:categoryFilter = 'ALLERGENS' AND category = 'ALLERGEN')
            OR (:categoryFilter = 'COSMETIC' AND (domain = 'COSMETIC' OR category = 'COSMETIC_INCI'))
            OR (:categoryFilter = 'AMBIGUOUS' AND TRIM(ambiguousPresetsCsv) <> '')
            OR :categoryFilter NOT IN ('ALL', 'E_NUMBERS', 'ALLERGENS', 'COSMETIC', 'AMBIGUOUS')
        )
        ORDER BY canonicalName ASC
        LIMIT :limit
        """,
    )
    suspend fun searchFallbackLikeFiltered(
        query: String,
        categoryFilter: String?,
        limit: Int = 80,
    ): List<IngredientEntity>

    @Query(
        """
        SELECT * FROM ingredient_entries
        WHERE canonicalName LIKE '%' || :query || '%' ESCAPE '\'
           OR COALESCE(code, '') LIKE '%' || :query || '%' ESCAPE '\'
           OR synonymsPipe LIKE '%' || :query || '%' ESCAPE '\'
        ORDER BY canonicalName ASC
        LIMIT :limit
        """,
    )
    suspend fun searchFallbackLike(
        query: String,
        limit: Int = 80,
    ): List<IngredientEntity>

    @Query("SELECT * FROM ingredient_entries WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<String>): List<IngredientEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<IngredientEntity>)
}

@Dao
interface FamilyProfileDao {
    @Query("SELECT * FROM family_profiles ORDER BY id ASC")
    fun observeAll(): Flow<List<FamilyProfileEntity>>

    @Query("SELECT * FROM family_profiles ORDER BY id ASC")
    suspend fun getAll(): List<FamilyProfileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(profile: FamilyProfileEntity): Long

    @Update
    suspend fun update(profile: FamilyProfileEntity)

    @Query("DELETE FROM family_profiles WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM family_profiles")
    suspend fun count(): Int
}

@Dao
interface SavedScanDao {
    @Query("SELECT * FROM saved_scans ORDER BY createdAtEpochMs DESC")
    fun observeAll(): Flow<List<SavedScanEntity>>

    @Query("SELECT * FROM saved_scans WHERE isInPantryAudit = 1 ORDER BY createdAtEpochMs DESC")
    fun observePantryAudit(): Flow<List<SavedScanEntity>>

    @Query("SELECT * FROM saved_scans ORDER BY createdAtEpochMs DESC")
    suspend fun getAllOnce(): List<SavedScanEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(scan: SavedScanEntity): Long

    @Query("UPDATE saved_scans SET isInPantryAudit = :inAudit WHERE id = :id")
    suspend fun setInPantryAudit(
        id: Long,
        inAudit: Boolean,
    )

    @Query("DELETE FROM saved_scans WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM saved_scans")
    suspend fun deleteAll()
}

@Dao
interface BarcodeMemoryDao {
    @Query("SELECT * FROM barcode_memory ORDER BY updatedAtEpochMs DESC")
    fun observeAll(): Flow<List<BarcodeMemoryEntity>>

    @Query("SELECT * FROM barcode_memory ORDER BY updatedAtEpochMs DESC")
    suspend fun getAllOnce(): List<BarcodeMemoryEntity>

    @Query("SELECT * FROM barcode_memory WHERE barcode = :barcode LIMIT 1")
    suspend fun findByBarcode(barcode: String): BarcodeMemoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: BarcodeMemoryEntity)

    @Query("DELETE FROM barcode_memory WHERE barcode = :barcode")
    suspend fun deleteByBarcode(barcode: String)

    @Query("DELETE FROM barcode_memory")
    suspend fun deleteAll()
}
