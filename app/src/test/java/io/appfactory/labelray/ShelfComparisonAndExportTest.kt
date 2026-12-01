package io.appfactory.labelray

import io.appfactory.labelray.domain.engine.IngredientMatcher
import io.appfactory.labelray.domain.engine.ShelfComparisonEngine
import io.appfactory.labelray.domain.export.PantryAuditExporter
import io.appfactory.labelray.domain.model.DietaryPreset
import io.appfactory.labelray.domain.model.FamilyMemberProfile
import io.appfactory.labelray.domain.model.IngredientCategory
import io.appfactory.labelray.domain.model.IngredientEntry
import io.appfactory.labelray.domain.model.IngredientOrigin
import io.appfactory.labelray.domain.model.OverallVerdict
import io.appfactory.labelray.domain.model.SavedScanRecord
import io.appfactory.labelray.domain.model.ScanMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShelfComparisonAndExportTest {
    private val sampleEntries =
        listOf(
            IngredientEntry(
                id = "E471",
                canonicalName = "E471 Emulsifier",
                code = "E471",
                category = IngredientCategory.EMULSIFIER,
                domain = "FOOD",
                origin = IngredientOrigin.MIXED_SOURCE,
                plainEnglishSummary = "Mixed-origin emulsifier.",
                ambiguityNote = "",
                avoidPresets = emptySet(),
                ambiguousPresets = setOf(DietaryPreset.VEGAN.id),
                synonyms = emptyList(),
            ),
            IngredientEntry(
                id = "WHEY",
                canonicalName = "Whey Powder",
                code = null,
                category = IngredientCategory.ALLERGEN,
                domain = "FOOD",
                origin = IngredientOrigin.ANIMAL,
                plainEnglishSummary = "Dairy protein.",
                ambiguityNote = "",
                avoidPresets = setOf(DietaryPreset.VEGAN.id, DietaryPreset.DAIRY_FREE.id),
                ambiguousPresets = emptySet(),
                synonyms = listOf("whey"),
            ),
            IngredientEntry(
                id = "CANOLA",
                canonicalName = "Canola Oil",
                code = null,
                category = IngredientCategory.OIL_FAT,
                domain = "FOOD",
                origin = IngredientOrigin.PLANT,
                plainEnglishSummary = "Refined seed oil.",
                ambiguityNote = "",
                avoidPresets = setOf(DietaryPreset.SEED_OIL_FREE.id),
                ambiguousPresets = emptySet(),
                synonyms = listOf("rapeseed oil"),
            ),
        )

    @Test
    fun shelfComparison_identifiesSharedUniqueTriggersMacroDeltasAndWinner() {
        val matcher = IngredientMatcher(sampleEntries)
        val profiles =
            listOf(
                FamilyMemberProfile(
                    id = 1L,
                    name = "Alex",
                    presets = setOf(DietaryPreset.VEGAN, DietaryPreset.SEED_OIL_FREE),
                ),
            )

        val left =
            matcher.analyze(
                rawText =
                """
                    Cookie Alpha
                    Ingredients: Oats, whey powder, E471.
                    May contain: peanuts.
                    Calories: 190 kcal
                    Total Sugars: 11g
                    Protein: 3g
                """.trimIndent(),
                scanMode = ScanMode.FOOD,
                profiles = profiles,
            )
        val right =
            matcher.analyze(
                rawText =
                """
                    Bar Beta
                    Ingredients: Oats, canola oil, E471.
                    Calories: 160 kcal
                    Total Sugars: 7g
                """.trimIndent(),
                scanMode = ScanMode.FOOD,
                profiles = profiles,
            )

        val comparison = ShelfComparisonEngine.compare(left, right)

        assertEquals("Cookie Alpha", comparison.leftName)
        assertEquals("Bar Beta", comparison.rightName)
        assertEquals(listOf("E471 Emulsifier"), comparison.sharedTriggers)
        assertEquals(listOf("Whey Powder"), comparison.uniqueLeftTriggers)
        assertEquals(listOf("Canola Oil"), comparison.uniqueRightTriggers)
        assertTrue(comparison.leftCrossContact.any { it.contains("peanuts", ignoreCase = true) })

        val deltaMap = comparison.macroDeltas.associateBy { it.label }
        assertEquals("-30 kcal (B vs A)", deltaMap["Calories"]?.deltaLabel)
        assertEquals("-4 g (B vs A)", deltaMap["Sugars"]?.deltaLabel)
        assertEquals("N/A", deltaMap["Protein"]?.deltaLabel)
        assertTrue(comparison.cleanerChoiceSummary.contains("same Avoid (1) and Check (1) counts"))
    }

    @Test
    fun shelfComparison_prefersFewerAvoidTriggersInSummary() {
        val matcher = IngredientMatcher(sampleEntries)
        val profiles = listOf(FamilyMemberProfile(id = 1L, name = "Alex", presets = setOf(DietaryPreset.VEGAN)))

        val dirty =
            matcher.analyze(
                rawText = "Product A\nIngredients: Whey powder, E471.",
                scanMode = ScanMode.FOOD,
                profiles = profiles,
            )
        val clean =
            matcher.analyze(
                rawText = "Product B\nIngredients: Oats, sea salt.",
                scanMode = ScanMode.FOOD,
                profiles = profiles,
            )

        val comparison = ShelfComparisonEngine.compare(dirty, clean)
        assertTrue(comparison.cleanerChoiceSummary.contains("Product B has fewer Avoid triggers (0 vs 1)"))
    }

    @Test
    fun pantryAuditExporter_handlesEmptyRecordsCleanly() {
        val md = PantryAuditExporter.toMarkdown(emptyList(), "Alex (Vegan)")
        assertTrue(md.contains("- **Items Audited**: 0"))
        assertTrue(md.contains("_No items selected in Pantry Audit._"))

        val csvLines = PantryAuditExporter.toCsv(emptyList()).trim().lines()
        assertEquals(1, csvLines.size)
        assertEquals(
            "id,product_name,scan_mode,verdict,avoid_count,ambiguous_count,safe_count,barcode,flags,scanned_at",
            csvLines.first(),
        )
    }

    @Test
    fun pantryAuditExporter_escapesQuotesPipesAndNewlinesInMarkdownAndCsv() {
        val record =
            SavedScanRecord(
                id = 7L,
                productName = "Artisan \"Oat | Choco\" Bar",
                barcode = "5012345678900",
                scanMode = ScanMode.FOOD,
                overallVerdict = OverallVerdict.AVOID,
                avoidCount = 1,
                ambiguousCount = 2,
                safeCount = 3,
                rawText = "Ingredients:\nRolled oats,\r\nwhey powder",
                summaryNotes = "Line 1\n\"Quoted\" | Note",
                isInPantryAudit = true,
                createdAtEpochMs = 1_700_000_000_000L,
            )

        val md = PantryAuditExporter.toMarkdown(listOf(record), "Maya")
        assertTrue(md.contains("Artisan \"Oat \\| Choco\" Bar"))
        assertTrue(md.contains("- **Scanned Text**: Ingredients: Rolled oats,"))

        val csvLines = PantryAuditExporter.toCsv(listOf(record)).trim().lines()
        assertEquals(2, csvLines.size)
        val dataLine = csvLines[1]
        assertTrue(dataLine.contains("\"Artisan \"\"Oat | Choco\"\" Bar\""))
        assertTrue(dataLine.contains("\"Line 1 \"\"Quoted\"\" | Note\""))
    }
}
