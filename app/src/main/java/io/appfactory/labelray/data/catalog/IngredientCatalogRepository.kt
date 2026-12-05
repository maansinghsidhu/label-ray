package io.appfactory.labelray.data.catalog

import android.content.Context
import androidx.room.withTransaction
import io.appfactory.labelray.data.local.IngredientEntity
import io.appfactory.labelray.data.local.LabelRayDatabase
import io.appfactory.labelray.domain.engine.IngredientMatcher
import io.appfactory.labelray.domain.model.CatalogSeedItem
import io.appfactory.labelray.domain.model.IngredientCategory
import io.appfactory.labelray.domain.model.IngredientEntry
import io.appfactory.labelray.domain.model.IngredientOrigin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.IOException

interface IngredientCatalogRepository {
    suspend fun ensureSeededAndGetMatcher(): IngredientMatcher

    suspend fun searchGlossary(
        query: String,
        categoryFilter: String? = null,
        limit: Int = 80,
    ): List<IngredientEntry>

    suspend fun getEntryById(id: String): IngredientEntry?

    suspend fun totalSearchableTermsCount(): Int
}

class SeededIngredientCatalogRepository(
    private val context: Context,
    private val database: LabelRayDatabase,
) : IngredientCatalogRepository {
    private val json = Json { ignoreUnknownKeys = true }
    private val initMutex = Mutex()

    @Volatile
    private var cachedEntries: List<IngredientEntry>? = null

    @Volatile
    private var cachedMatcher: IngredientMatcher? = null

    override suspend fun ensureSeededAndGetMatcher(): IngredientMatcher {
        cachedMatcher?.let { return it }
        return initMutex.withLock {
            cachedMatcher?.let { return@withLock it }
            withContext(Dispatchers.IO) {
                val entries = loadOrSeedEntries()
                cachedEntries = entries
                IngredientMatcher(entries).also { cachedMatcher = it }
            }
        }
    }

    override suspend fun searchGlossary(
        query: String,
        categoryFilter: String?,
        limit: Int,
    ): List<IngredientEntry> = withContext(Dispatchers.IO) {
        ensureSeededAndGetMatcher()
        val dao = database.ingredientDao()
        val trimmed = query.trim()
        val entities =
            if (trimmed.isEmpty()) {
                dao.getTopFiltered(categoryFilter, limit)
            } else {
                val ftsIds = database.queryFts5Ids(trimmed, limit, categoryFilter)
                if (ftsIds != null) {
                    if (ftsIds.isEmpty()) {
                        emptyList()
                    } else {
                        val fetched =
                            ftsIds
                                .chunked(SQLITE_MAX_BIND_PARAMS)
                                .flatMap { batch -> dao.getByIds(batch) }
                                .associateBy { it.id }
                        ftsIds.mapNotNull { fetched[it] }
                    }
                } else {
                    dao.searchFallbackLikeFiltered(escapeSqlLike(trimmed), categoryFilter, limit)
                }
            }
        entities
            .asSequence()
            .map { it.toDomain() }
            .filter { entry ->
                when (categoryFilter) {
                    null, "ALL" -> true
                    "E_NUMBERS" -> entry.code?.startsWith("E", ignoreCase = true) == true
                    "ALLERGENS" -> entry.category == IngredientCategory.ALLERGEN
                    "COSMETIC" -> entry.domain == "COSMETIC" || entry.category == IngredientCategory.COSMETIC_INCI
                    "AMBIGUOUS" -> entry.ambiguousPresets.isNotEmpty()
                    else -> true
                }
            }.take(limit)
            .toList()
    }

    override suspend fun getEntryById(id: String): IngredientEntry? = withContext(Dispatchers.IO) {
        if (id.isBlank()) return@withContext null
        ensureSeededAndGetMatcher()
        database.ingredientDao().getByIds(listOf(id)).firstOrNull()?.toDomain()
    }

    override suspend fun totalSearchableTermsCount(): Int {
        ensureSeededAndGetMatcher()
        val entries = cachedEntries.orEmpty()
        return entries.sumOf { entry ->
            1 + (if (entry.code != null) 1 else 0) + entry.synonyms.size
        }
    }

    private suspend fun loadOrSeedEntries(): List<IngredientEntry> {
        val dao = database.ingredientDao()
        val existingCount = dao.count()
        if (existingCount > 0) {
            val existing = dao.getAll()
            if (!database.isFts5Populated()) {
                database.rebuildFts5Index(existing)
            }
            return existing.map { it.toDomain() }
        }

        val assetFiles =
            listOf(
                "catalog/e_numbers_catalog.json",
                "catalog/allergens_diet_catalog.json",
                "catalog/cosmetic_inci_catalog.json",
            )
        val entities = mutableListOf<IngredientEntity>()
        val seenIds = HashSet<String>()
        for (assetPath in assetFiles) {
            val seeds = readAssetCatalog(assetPath)
            for (seed in seeds) {
                if (!seenIds.add(seed.id)) continue
                entities += seed.toEntity()
            }
        }
        if (entities.isNotEmpty()) {
            database.withTransaction {
                dao.upsertAll(entities)
                database.rebuildFts5Index(entities)
            }
        }
        return entities.map { it.toDomain() }
    }

    private fun escapeSqlLike(input: String): String = input
        .replace("\\", "\\\\")
        .replace("%", "\\%")
        .replace("_", "\\_")

    private fun readAssetCatalog(path: String): List<CatalogSeedItem> = try {
        val raw = context.assets.open(path).bufferedReader().use { it.readText() }
        json.decodeFromString<List<CatalogSeedItem>>(raw)
    } catch (_: IOException) {
        emptyList()
    } catch (_: IllegalArgumentException) {
        emptyList()
    }

    private fun CatalogSeedItem.toEntity(): IngredientEntity = IngredientEntity(
        id = id,
        canonicalName = canonicalName,
        code = code?.takeIf { it.isNotBlank() },
        category = category,
        domain = domain,
        origin = origin,
        plainEnglishSummary = plainEnglishSummary,
        ambiguityNote = ambiguityNote,
        avoidPresetsCsv = avoidPresets.joinToString(","),
        ambiguousPresetsCsv = ambiguousPresets.joinToString(","),
        synonymsPipe = synonyms.joinToString("|"),
    )

    private fun IngredientEntity.toDomain(): IngredientEntry = IngredientEntry(
        id = id,
        canonicalName = canonicalName,
        code = code,
        category =
        runCatching { IngredientCategory.valueOf(category) }
            .getOrDefault(IngredientCategory.OTHER),
        domain = domain,
        origin =
        runCatching { IngredientOrigin.valueOf(origin) }
            .getOrDefault(IngredientOrigin.UNKNOWN),
        plainEnglishSummary = plainEnglishSummary,
        ambiguityNote = ambiguityNote,
        avoidPresets = avoidPresetsCsv.split(',').filter { it.isNotBlank() }.toSet(),
        ambiguousPresets = ambiguousPresetsCsv.split(',').filter { it.isNotBlank() }.toSet(),
        synonyms = synonymsPipe.split('|').filter { it.isNotBlank() },
    )

    companion object {
        private const val SQLITE_MAX_BIND_PARAMS = 900
    }
}
