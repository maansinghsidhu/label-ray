package io.appfactory.labelray.domain.model

import kotlinx.serialization.Serializable

enum class ScanMode {
    FOOD,
    COSMETIC_INCI,
}

enum class IngredientSeverity {
    AVOID,
    AMBIGUOUS,
    SAFE,
}

enum class IngredientOrigin(val displayLabel: String) {
    PLANT("Plant-Derived"),
    ANIMAL("Animal-Derived"),
    MINERAL("Mineral / Inorganic"),
    SYNTHETIC("Synthetic / Chemical"),
    MICROBIAL_FERMENTATION("Microbial / Fermentation"),
    MIXED_SOURCE("Mixed / Source-Dependent"),
    UNKNOWN("Source Unspecified"),
}

enum class IngredientCategory(val displayLabel: String) {
    ADDITIVE("Food Additive"),
    ALLERGEN("Allergen / Sensitivity"),
    COSMETIC_INCI("Cosmetic INCI"),
    OIL_FAT("Oil & Fat"),
    SWEETENER("Sweetener"),
    COLORANT("Colorant / Dye"),
    PRESERVATIVE("Preservative"),
    EMULSIFIER("Emulsifier / Stabilizer"),
    FLAVOR_ENHANCER("Flavor & Seasoning"),
    OTHER("General Ingredient"),
}

enum class DietaryPreset(
    val id: String,
    val displayName: String,
    val shortLabel: String,
    val scope: ScanMode?,
    val description: String,
) {
    VEGAN(
        id = "VEGAN",
        displayName = "Vegan",
        shortLabel = "Vegan",
        scope = null,
        description = "Flags animal-derived ingredients and ambiguous animal/plant additives.",
    ),
    HALAL_CHECK(
        id = "HALAL_CHECK",
        displayName = "Halal-Check",
        shortLabel = "Halal",
        scope = ScanMode.FOOD,
        description = "Flags pork/alcohol derivatives and ambiguous gelatin, enzymes, or E471/E472.",
    ),
    GLUTEN_FREE(
        id = "GLUTEN_FREE",
        displayName = "Gluten-Free",
        shortLabel = "Gluten",
        scope = ScanMode.FOOD,
        description = "Flags wheat, barley, rye, triticale, malt, spelt, and hidden gluten binders.",
    ),
    NUT_ALLERGY(
        id = "NUT_ALLERGY",
        displayName = "Peanut & Tree Nut",
        shortLabel = "Nuts",
        scope = ScanMode.FOOD,
        description = "Flags peanuts, tree nuts, nut oils, marzipan, and hidden nut derivatives.",
    ),
    DAIRY_FREE(
        id = "DAIRY_FREE",
        displayName = "Dairy-Free",
        shortLabel = "Dairy",
        scope = ScanMode.FOOD,
        description = "Flags milk, casein, whey, lactose, butterfat, ghee, and sodium caseinate.",
    ),
    SOY_FREE(
        id = "SOY_FREE",
        displayName = "Soy-Free",
        shortLabel = "Soy",
        scope = ScanMode.FOOD,
        description = "Flags soy, edamame, tofu, tamari, hydrolyzed soy, and soy lecithin checks.",
    ),
    SESAME_FREE(
        id = "SESAME_FREE",
        displayName = "Sesame-Free",
        shortLabel = "Sesame",
        scope = ScanMode.FOOD,
        description = "Flags sesame seed, tahini, gingelly, benne, and sesame oil.",
    ),
    SEED_OIL_FREE(
        id = "SEED_OIL_FREE",
        displayName = "Seed-Oil Free",
        shortLabel = "Seed Oils",
        scope = ScanMode.FOOD,
        description = "Flags canola/rapeseed, soybean, corn, sunflower, safflower, and cottonseed oils.",
    ),
    FRAGRANCE_SULFATE_FREE(
        id = "FRAGRANCE_SULFATE_FREE",
        displayName = "Fragrance & Sulfate-Free",
        shortLabel = "INCI Gentle",
        scope = ScanMode.COSMETIC_INCI,
        description = "Flags parfum, fragrance allergens, SLS/SLES sulfates, parabens, and harsh PEGs.",
    ),
}

@Serializable
data class CatalogSeedItem(
    val id: String,
    val canonicalName: String,
    val code: String? = null,
    val category: String,
    val domain: String,
    val origin: String,
    val plainEnglishSummary: String,
    val ambiguityNote: String = "",
    val avoidPresets: List<String> = emptyList(),
    val ambiguousPresets: List<String> = emptyList(),
    val synonyms: List<String> = emptyList(),
)

data class IngredientEntry(
    val id: String,
    val canonicalName: String,
    val code: String?,
    val category: IngredientCategory,
    val domain: String,
    val origin: IngredientOrigin,
    val plainEnglishSummary: String,
    val ambiguityNote: String,
    val avoidPresets: Set<String>,
    val ambiguousPresets: Set<String>,
    val synonyms: List<String>,
)

data class FamilyMemberProfile(
    val id: Long = 0L,
    val name: String,
    val avatarColorHex: String = "#15803D",
    val presets: Set<DietaryPreset>,
    val customAvoidTerms: List<String> = emptyList(),
    val isActive: Boolean = true,
)

@Serializable
data class NormalizedBoundingBox(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
)

@Serializable
data class OcrTokenBox(
    val text: String,
    val box: NormalizedBoundingBox? = null,
    val lineIndex: Int = 0,
    val confidence: Float = 1f,
)

data class MemberTriggerHit(
    val memberName: String,
    val severity: IngredientSeverity,
    val reasons: List<String>,
)

data class MatchedIngredientHighlight(
    val id: String,
    val matchedText: String,
    val canonicalName: String,
    val code: String?,
    val severity: IngredientSeverity,
    val origin: IngredientOrigin,
    val category: IngredientCategory,
    val plainEnglishSummary: String,
    val ambiguityNote: String,
    val synonyms: List<String>,
    val triggeredReasons: List<String>,
    val triggeredMembers: List<MemberTriggerHit>,
    val isCrossContactWarning: Boolean,
    val boxes: List<NormalizedBoundingBox>,
)

data class MacroField(
    val label: String,
    val value: String,
    val unit: String,
    val numericValue: Double? = null,
)

data class StructuredLabelFields(
    val productTitleGuess: String? = null,
    val ingredientsSection: String = "",
    val parsedIngredients: List<String> = emptyList(),
    val mayContainWarnings: List<String> = emptyList(),
    val servingSize: String? = null,
    val servingsPerContainer: String? = null,
    val macros: List<MacroField> = emptyList(),
    val parserEngineName: String = "On-Device Layout Parser",
)

enum class OverallVerdict(val label: String, val glyph: String) {
    AVOID("AVOID — TRIGGER FOUND", "▲"),
    CHECK("CHECK — AMBIGUOUS ITEMS", "◆"),
    SAFE("SAFE FOR PROFILE", "●"),
    NEUTRAL("SCAN A LABEL TO INSPECT", "○"),
}

data class LabelScanAnalysis(
    val rawText: String,
    val scanMode: ScanMode,
    val overallVerdict: OverallVerdict,
    val highlights: List<MatchedIngredientHighlight>,
    val avoidCount: Int,
    val ambiguousCount: Int,
    val safeCount: Int,
    val structuredFields: StructuredLabelFields,
    val detectedBarcode: String? = null,
    val knownBarcodeProductName: String? = null,
    val ocrEngineLabel: String = "Offline Analyzer",
    val ocrTokens: List<OcrTokenBox> = emptyList(),
    val timestampEpochMs: Long = System.currentTimeMillis(),
)

data class SavedScanRecord(
    val id: Long = 0L,
    val productName: String,
    val barcode: String? = null,
    val scanMode: ScanMode = ScanMode.FOOD,
    val overallVerdict: OverallVerdict,
    val avoidCount: Int,
    val ambiguousCount: Int,
    val safeCount: Int,
    val rawText: String,
    val summaryNotes: String = "",
    val isInPantryAudit: Boolean = false,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
)

data class BarcodeMemoryRecord(
    val barcode: String,
    val productName: String,
    val brand: String = "",
    val scanMode: ScanMode = ScanMode.FOOD,
    val lastRawIngredients: String,
    val lastVerdict: OverallVerdict,
    val updatedAtEpochMs: Long = System.currentTimeMillis(),
)
