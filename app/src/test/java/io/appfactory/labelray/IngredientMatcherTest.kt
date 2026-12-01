package io.appfactory.labelray

import io.appfactory.labelray.domain.engine.IngredientMatcher
import io.appfactory.labelray.domain.model.DietaryPreset
import io.appfactory.labelray.domain.model.FamilyMemberProfile
import io.appfactory.labelray.domain.model.IngredientCategory
import io.appfactory.labelray.domain.model.IngredientEntry
import io.appfactory.labelray.domain.model.IngredientOrigin
import io.appfactory.labelray.domain.model.IngredientSeverity
import io.appfactory.labelray.domain.model.OverallVerdict
import io.appfactory.labelray.domain.model.ScanMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IngredientMatcherTest {
    private val e471Entry =
        IngredientEntry(
            id = "E471",
            canonicalName = "Mono- and Diglycerides of Fatty Acids",
            code = "E471",
            category = IngredientCategory.EMULSIFIER,
            domain = "FOOD",
            origin = IngredientOrigin.MIXED_SOURCE,
            plainEnglishSummary = "Emulsifier from plant oils or animal fats.",
            ambiguityNote = "May be pork or beef derived unless certified vegan/halal.",
            avoidPresets = emptySet(),
            ambiguousPresets = setOf(DietaryPreset.VEGAN.id, DietaryPreset.HALAL_CHECK.id),
            synonyms = listOf("INS 471", "mono and diglycerides"),
        )

    private val oatEntry =
        IngredientEntry(
            id = "OAT",
            canonicalName = "Oat",
            code = null,
            category = IngredientCategory.ALLERGEN,
            domain = "FOOD",
            origin = IngredientOrigin.PLANT,
            plainEnglishSummary = "Cereal grain often cross-contaminated with gluten.",
            ambiguityNote = "Verify certified gluten-free oats.",
            avoidPresets = emptySet(),
            ambiguousPresets = setOf(DietaryPreset.GLUTEN_FREE.id),
            synonyms = listOf("rolled oats"),
        )

    private val soyEntry =
        IngredientEntry(
            id = "SOY",
            canonicalName = "Soy",
            code = null,
            category = IngredientCategory.ALLERGEN,
            domain = "FOOD",
            origin = IngredientOrigin.PLANT,
            plainEnglishSummary = "Soybean allergen.",
            ambiguityNote = "",
            avoidPresets = setOf(DietaryPreset.SOY_FREE.id),
            ambiguousPresets = emptySet(),
            synonyms = listOf("soybean", "soy lecithin"),
        )

    private val wheyEntry =
        IngredientEntry(
            id = "WHEY",
            canonicalName = "Whey Powder",
            code = null,
            category = IngredientCategory.ALLERGEN,
            domain = "FOOD",
            origin = IngredientOrigin.ANIMAL,
            plainEnglishSummary = "Milk protein derived from dairy.",
            ambiguityNote = "",
            avoidPresets = setOf(DietaryPreset.DAIRY_FREE.id, DietaryPreset.VEGAN.id),
            ambiguousPresets = emptySet(),
            synonyms = listOf("whey", "sweet whey"),
        )

    private val peanutEntry =
        IngredientEntry(
            id = "PEANUT",
            canonicalName = "Peanut",
            code = null,
            category = IngredientCategory.ALLERGEN,
            domain = "FOOD",
            origin = IngredientOrigin.PLANT,
            plainEnglishSummary = "Legume allergen.",
            ambiguityNote = "",
            avoidPresets = setOf(DietaryPreset.NUT_ALLERGY.id),
            ambiguousPresets = emptySet(),
            synonyms = listOf("peanuts", "arachis"),
        )

    @Test
    fun analyze_normalizesE471VariantsAndIns471() {
        val matcher = IngredientMatcher(listOf(e471Entry))
        val profile = listOf(FamilyMemberProfile(id = 1L, name = "Sam", presets = setOf(DietaryPreset.HALAL_CHECK)))

        val variants = listOf("E471", "E 471", "E-471", "INS 471")
        for (token in variants) {
            val analysis =
                matcher.analyze(
                    rawText = "Ingredients: Sugar, $token, salt.",
                    scanMode = ScanMode.FOOD,
                    profiles = profile,
                )
            assertEquals("Failed to match variant $token", 1, analysis.highlights.size)
            assertEquals("E471", analysis.highlights.first().id)
            assertEquals(IngredientSeverity.AMBIGUOUS, analysis.highlights.first().severity)
            assertEquals(OverallVerdict.CHECK, analysis.overallVerdict)
        }
    }

    @Test
    fun analyze_respectsWholePhraseBoundaries() {
        val matcher = IngredientMatcher(listOf(oatEntry, soyEntry))
        val profile =
            listOf(
                FamilyMemberProfile(
                    id = 1L,
                    name = "Alex",
                    presets = setOf(DietaryPreset.GLUTEN_FREE, DietaryPreset.SOY_FREE),
                ),
            )

        val analysis =
            matcher.analyze(
                rawText = "Ingredients: Sugar coated almonds, polysorbate 80, sea salt.",
                scanMode = ScanMode.FOOD,
                profiles = profile,
            )

        assertTrue(analysis.highlights.isEmpty())
        assertEquals(OverallVerdict.NEUTRAL, analysis.overallVerdict)
    }

    @Test
    fun analyze_evaluatesMultiMemberFamilySweepAndCustomAvoidTerms() {
        val matcher = IngredientMatcher(listOf(e471Entry, wheyEntry))
        val profiles =
            listOf(
                FamilyMemberProfile(
                    id = 1L,
                    name = "Maya",
                    presets = setOf(DietaryPreset.DAIRY_FREE),
                    customAvoidTerms = listOf("stevia"),
                    isActive = true,
                ),
                FamilyMemberProfile(
                    id = 2L,
                    name = "Sam",
                    presets = setOf(DietaryPreset.HALAL_CHECK),
                    isActive = true,
                ),
                FamilyMemberProfile(
                    id = 3L,
                    name = "Inactive Guest",
                    presets = setOf(DietaryPreset.VEGAN),
                    customAvoidTerms = listOf("salt"),
                    isActive = false,
                ),
            )

        val analysis =
            matcher.analyze(
                rawText = "Ingredients: Whey powder, E 471, stevia leaf extract, sea salt.",
                scanMode = ScanMode.FOOD,
                profiles = profiles,
            )

        assertEquals(OverallVerdict.AVOID, analysis.overallVerdict)
        assertEquals(2, analysis.avoidCount)
        assertEquals(1, analysis.ambiguousCount)

        val wheyHit = analysis.highlights.first { it.id == "WHEY" }
        assertEquals(listOf("Maya"), wheyHit.triggeredMembers.map { it.memberName })

        val e471Hit = analysis.highlights.first { it.id == "E471" }
        assertEquals(listOf("Sam"), e471Hit.triggeredMembers.map { it.memberName })

        val customHit = analysis.highlights.first { it.id == "CUSTOM_STEVIA" }
        assertEquals(IngredientSeverity.AVOID, customHit.severity)
        assertEquals(listOf("Maya"), customHit.triggeredMembers.map { it.memberName })
        assertFalse(analysis.highlights.any { it.id == "CUSTOM_SALT" })
    }

    @Test
    fun analyze_marksMayContainCrossContactWarnings() {
        val matcher = IngredientMatcher(listOf(peanutEntry, wheyEntry))
        val profiles =
            listOf(
                FamilyMemberProfile(
                    id = 1L,
                    name = "Maya",
                    presets = setOf(DietaryPreset.NUT_ALLERGY, DietaryPreset.DAIRY_FREE),
                    customAvoidTerms = listOf("sesame"),
                ),
            )

        val analysis =
            matcher.analyze(
                rawText =
                """
                    Ingredients: Rolled oats, whey powder, cane sugar.
                    May contain: peanuts, sesame.
                """.trimIndent(),
                scanMode = ScanMode.FOOD,
                profiles = profiles,
            )

        val peanutHit = analysis.highlights.first { it.id == "PEANUT" }
        assertTrue(peanutHit.isCrossContactWarning)
        assertEquals(IngredientSeverity.AMBIGUOUS, peanutHit.severity)
        assertTrue(peanutHit.triggeredReasons.any { it.contains("May Contain") })

        val sesameCustomHit = analysis.highlights.first { it.id == "CUSTOM_SESAME" }
        assertTrue(sesameCustomHit.isCrossContactWarning)

        val wheyHit = analysis.highlights.first { it.id == "WHEY" }
        assertFalse(wheyHit.isCrossContactWarning)
        assertEquals(IngredientSeverity.AVOID, wheyHit.severity)
    }
}
