package io.appfactory.labelray.domain.model

import androidx.annotation.StringRes
import io.appfactory.labelray.R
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

enum class IngredientOrigin(
    val displayLabel: String,
    @StringRes val labelRes: Int,
) {
    PLANT("Plant-Derived", R.string.origin_plant),
    ANIMAL("Animal-Derived", R.string.origin_animal),
    MINERAL("Mineral / Inorganic", R.string.origin_mineral),
    SYNTHETIC("Synthetic / Chemical", R.string.origin_synthetic),
    MICROBIAL_FERMENTATION("Microbial / Fermentation", R.string.origin_microbial_fermentation),
    MIXED_SOURCE("Mixed / Source-Dependent", R.string.origin_mixed_source),
    UNKNOWN("Source Unspecified", R.string.origin_unknown),
}

enum class IngredientCategory(
    val displayLabel: String,
    @StringRes val labelRes: Int,
) {
    ADDITIVE("Food Additive", R.string.category_additive),
    ALLERGEN("Allergen / Sensitivity", R.string.category_allergen),
    COSMETIC_INCI("Cosmetic INCI", R.string.category_cosmetic_inci),
    OIL_FAT("Oil & Fat", R.string.category_oil_fat),
    SWEETENER("Sweetener", R.string.category_sweetener),
    COLORANT("Colorant / Dye", R.string.category_colorant),
    PRESERVATIVE("Preservative", R.string.category_preservative),
    EMULSIFIER("Emulsifier / Stabilizer", R.string.category_emulsifier),
    FLAVOR_ENHANCER("Flavor & Seasoning", R.string.category_flavor_enhancer),
    OTHER("General Ingredient", R.string.category_other),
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
    ;

    @get:StringRes
    val displayNameRes: Int
        get() =
            when (this) {
                VEGAN -> R.string.preset_vegan_name
                HALAL_CHECK -> R.string.preset_halal_name
                GLUTEN_FREE -> R.string.preset_gluten_name
                NUT_ALLERGY -> R.string.preset_nut_name
                DAIRY_FREE -> R.string.preset_dairy_name
                SOY_FREE -> R.string.preset_soy_name
                SESAME_FREE -> R.string.preset_sesame_name
                SEED_OIL_FREE -> R.string.preset_seed_oil_name
                FRAGRANCE_SULFATE_FREE -> R.string.preset_fragrance_sulfate_name
            }

    @get:StringRes
    val shortLabelRes: Int
        get() =
            when (this) {
                VEGAN -> R.string.preset_vegan_short
                HALAL_CHECK -> R.string.preset_halal_short
                GLUTEN_FREE -> R.string.preset_gluten_short
                NUT_ALLERGY -> R.string.preset_nut_short
                DAIRY_FREE -> R.string.preset_dairy_short
                SOY_FREE -> R.string.preset_soy_short
                SESAME_FREE -> R.string.preset_sesame_short
                SEED_OIL_FREE -> R.string.preset_seed_oil_short
                FRAGRANCE_SULFATE_FREE -> R.string.preset_fragrance_sulfate_short
            }

    @get:StringRes
    val descriptionRes: Int
        get() =
            when (this) {
                VEGAN -> R.string.preset_vegan_desc
                HALAL_CHECK -> R.string.preset_halal_desc
                GLUTEN_FREE -> R.string.preset_gluten_desc
                NUT_ALLERGY -> R.string.preset_nut_desc
                DAIRY_FREE -> R.string.preset_dairy_desc
                SOY_FREE -> R.string.preset_soy_desc
                SESAME_FREE -> R.string.preset_sesame_desc
                SEED_OIL_FREE -> R.string.preset_seed_oil_desc
                FRAGRANCE_SULFATE_FREE -> R.string.preset_fragrance_sulfate_desc
            }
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

enum class TriggerReasonKind {
    PRESET_AVOID,
    PRESET_MAY_CONTAIN,
    PRESET_VERIFY_SOURCE,
    CROSS_CONTACT_NOTICE,
    CUSTOM_WATCHWORD,
    CUSTOM_AVOID_LIST,
}

data class TriggerReasonToken(
    val kind: TriggerReasonKind,
    val preset: DietaryPreset? = null,
)

data class MemberTriggerHit(
    val memberName: String,
    val severity: IngredientSeverity,
    val reasons: List<String>,
    val reasonTokens: List<TriggerReasonToken> = emptyList(),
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
    val reasonTokens: List<TriggerReasonToken> = emptyList(),
    val customWatchwordTerm: String? = null,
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

enum class OverallVerdict(
    val label: String,
    @StringRes val labelRes: Int,
    val glyph: String,
) {
    AVOID("AVOID — TRIGGER FOUND", R.string.verdict_avoid, "▲"),
    CHECK("CHECK — AMBIGUOUS ITEMS", R.string.verdict_check, "◆"),
    SAFE("SAFE FOR PROFILE", R.string.verdict_safe, "●"),
    NEUTRAL("SCAN A LABEL TO INSPECT", R.string.verdict_neutral, "○"),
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
