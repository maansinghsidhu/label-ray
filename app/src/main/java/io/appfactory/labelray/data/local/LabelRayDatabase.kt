package io.appfactory.labelray.data.local

import android.content.Context
import android.database.sqlite.SQLiteException
import android.os.Build
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import java.lang.ref.WeakReference

@Database(
    entities = [
        IngredientEntity::class,
        FamilyProfileEntity::class,
        SavedScanEntity::class,
        BarcodeMemoryEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class LabelRayDatabase : RoomDatabase() {
    abstract fun ingredientDao(): IngredientDao

    abstract fun familyProfileDao(): FamilyProfileDao

    abstract fun savedScanDao(): SavedScanDao

    abstract fun barcodeMemoryDao(): BarcodeMemoryDao

    /**
     * Builds and populates the SQLite FTS5 virtual table over [IngredientEntity] rows.
     * Gracefully degrades to SQLite LIKE search if a non-standard runtime lacks FTS5.
     */
    fun rebuildFts5Index(items: List<IngredientEntity>): Boolean = try {
        val db = openHelper.writableDatabase
        ensureFts5Table(db)
        db.beginTransaction()
        try {
            db.execSQL("DELETE FROM ingredient_fts")
            insertFtsRows(db, items)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        true
    } catch (_: SQLiteException) {
        false
    }

    private fun insertFtsRows(
        db: SupportSQLiteDatabase,
        items: List<IngredientEntity>,
    ) {
        val stmt =
            db.compileStatement(
                """
                    INSERT INTO ingredient_fts (entry_id, canonical_name, code, synonyms, plain_english)
                    VALUES (?, ?, ?, ?, ?)
                """.trimIndent(),
            )
        try {
            for (item in items) {
                stmt.clearBindings()
                stmt.bindString(1, item.id)
                stmt.bindString(2, item.canonicalName)
                stmt.bindString(3, item.code.orEmpty())
                stmt.bindString(4, item.synonymsPipe.replace('|', ' '))
                stmt.bindString(5, item.plainEnglishSummary)
                stmt.executeInsert()
            }
        } finally {
            stmt.close()
        }
    }

    fun isFts5Populated(): Boolean = try {
        val db = openHelper.readableDatabase
        ensureFts5Table(db)
        db.query("SELECT COUNT(*) FROM ingredient_fts").use { cursor ->
            cursor.moveToFirst() && cursor.getInt(0) > 0
        }
    } catch (_: SQLiteException) {
        false
    }

    /**
     * Queries the FTS5 virtual table using BM25 ranking; returns matching entry IDs.
     * Returns null when FTS5 is unavailable or syntax fails so caller falls back to Room LIKE.
     */
    fun queryFts5Ids(
        rawQuery: String,
        limit: Int = 80,
        categoryFilter: String? = null,
    ): List<String>? {
        val tokens =
            rawQuery
                .lowercase()
                .replace(Regex("""[^a-z0-9\s]"""), " ")
                .trim()
                .split(Regex("""\s+"""))
                .filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return null
        val matchExpr = tokens.joinToString(" ") { "$it*" }
        val predicate = categorySqlPredicate(categoryFilter)
        val sql =
            if (predicate == null) {
                """
                SELECT entry_id FROM ingredient_fts
                WHERE ingredient_fts MATCH ?
                ORDER BY bm25(ingredient_fts)
                LIMIT ?
                """.trimIndent()
            } else {
                """
                SELECT f.entry_id
                FROM ingredient_fts f
                JOIN ingredient_entries e ON e.id = f.entry_id
                WHERE ingredient_fts MATCH ? AND $predicate
                ORDER BY bm25(ingredient_fts)
                LIMIT ?
                """.trimIndent()
            }
        return try {
            val db = openHelper.readableDatabase
            val ids = mutableListOf<String>()
            db
                .query(sql, arrayOf(matchExpr, limit))
                .use { cursor ->
                    while (cursor.moveToNext()) {
                        ids += cursor.getString(0)
                    }
                }
            ids
        } catch (_: SQLiteException) {
            null
        }
    }

    private fun categorySqlPredicate(categoryFilter: String?): String? = when (categoryFilter) {
        null, "ALL" -> null
        "E_NUMBERS" -> "UPPER(COALESCE(e.code, '')) LIKE 'E%'"
        "ALLERGENS" -> "e.category = 'ALLERGEN'"
        "COSMETIC" -> "(e.domain = 'COSMETIC' OR e.category = 'COSMETIC_INCI')"
        "AMBIGUOUS" -> "TRIM(e.ambiguousPresetsCsv) <> ''"
        else -> null
    }

    @Volatile
    internal var isClosedManually: Boolean = false

    override fun close() {
        isClosedManually = true
        super.close()
    }

    companion object {
        @Volatile
        private var instance: LabelRayDatabase? = null

        @Volatile
        private var contextRef: WeakReference<Context>? = null

        fun getInstance(context: Context): LabelRayDatabase {
            val appCtx = context.applicationContext
            val existing = instance
            if (existing != null && contextRef?.get() === appCtx && !existing.isClosedManually) {
                return existing
            }
            return synchronized(this) {
                val cur = instance
                if (cur != null && contextRef?.get() === appCtx && !cur.isClosedManually) {
                    cur
                } else {
                    if (cur != null && !cur.isClosedManually) {
                        runCatching { cur.close() }
                    }
                    buildDatabase(appCtx).also {
                        instance = it
                        contextRef = WeakReference(appCtx)
                    }
                }
            }
        }

        private fun buildDatabase(context: Context): LabelRayDatabase {
            val isRobolectric = Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
            val builder =
                if (isRobolectric) {
                    Room
                        .inMemoryDatabaseBuilder(context, LabelRayDatabase::class.java)
                        .allowMainThreadQueries()
                } else {
                    Room.databaseBuilder(context, LabelRayDatabase::class.java, "label_ray.db")
                }
            return builder
                .addCallback(
                    object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            runCatching { ensureFts5Table(db) }
                        }
                    },
                ).build()
        }

        internal fun ensureFts5Table(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE VIRTUAL TABLE IF NOT EXISTS ingredient_fts USING fts5(
                    entry_id UNINDEXED,
                    canonical_name,
                    code,
                    synonyms,
                    plain_english,
                    tokenize = 'unicode61'
                )
                """.trimIndent(),
            )
        }
    }
}
