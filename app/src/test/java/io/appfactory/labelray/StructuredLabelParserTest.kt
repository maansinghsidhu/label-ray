package io.appfactory.labelray

import io.appfactory.labelray.domain.engine.StructuredLabelParser
import io.appfactory.labelray.domain.model.NormalizedBoundingBox
import io.appfactory.labelray.domain.model.OcrTokenBox
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StructuredLabelParserTest {
    @Test
    fun parse_extractsIngredientsWithNestedParenthesesCrossContactAndMacros() {
        val raw =
            """
            Artisan Oat & Choco Cookie
            Ingredients: Rolled oats, cane sugar, dark chocolate chips (sugar, cocoa mass, soy lecithin),
            whey powder, E471, sea salt.
            May contain: peanuts, tree nuts, sesame.
            Serving Size: 2 cookies (38g)
            Servings Per Container: 6
            Calories: 190 kcal
            Total Fat: 9g
            Total Sugars: 11g
            Protein: 3g
            Sodium: 115mg
            """.trimIndent()

        val result = StructuredLabelParser.parse(raw)

        assertEquals("Artisan Oat & Choco Cookie", result.productTitleGuess)
        assertEquals(
            listOf(
                "Rolled oats",
                "cane sugar",
                "dark chocolate chips (sugar, cocoa mass, soy lecithin)",
                "whey powder",
                "E471",
                "sea salt",
            ),
            result.parsedIngredients,
        )
        assertTrue(result.mayContainWarnings.any { it.contains("peanuts", ignoreCase = true) })
        assertEquals("2 cookies (38g)", result.servingSize)
        assertEquals("6", result.servingsPerContainer)

        val macroMap = result.macros.associateBy { it.label }
        assertEquals("190", macroMap["Calories"]?.value)
        assertEquals("kcal", macroMap["Calories"]?.unit)
        assertEquals("9", macroMap["Total Fat"]?.value)
        assertEquals("g", macroMap["Total Fat"]?.unit)
        assertEquals("11", macroMap["Sugars"]?.value)
        assertEquals("3", macroMap["Protein"]?.value)
        assertEquals("115", macroMap["Sodium"]?.value)
        assertEquals("mg", macroMap["Sodium"]?.unit)
    }

    @Test
    fun parse_extractsDeeplyNestedBracketsAndFacilityNotices() {
        val raw =
            """
            INCI: Aqua, Glycerin, Compound Blend [Tocopherol, Lecithin (Soybean)], Parfum.
            Processed in a facility that also handles milk and tree nuts.
            Contains: Soy.
            """.trimIndent()

        val result = StructuredLabelParser.parse(raw)

        assertEquals(
            listOf(
                "Aqua",
                "Glycerin",
                "Compound Blend [Tocopherol, Lecithin (Soybean)]",
                "Parfum",
            ),
            result.parsedIngredients,
        )
        assertEquals(2, result.mayContainWarnings.size)
        assertTrue(result.mayContainWarnings.any { it.contains("milk and tree nuts", ignoreCase = true) })
        assertTrue(result.mayContainWarnings.any { it.contains("Soy", ignoreCase = true) })
    }

    @Test
    fun parse_reconstructsOrderedLinesFromOcrTokenBoxes() {
        val tokens =
            listOf(
                OcrTokenBox("salt.", NormalizedBoundingBox(0.6f, 0.2f, 0.8f, 0.3f), lineIndex = 1),
                OcrTokenBox("Ingredients:", NormalizedBoundingBox(0.1f, 0.1f, 0.4f, 0.2f), lineIndex = 0),
                OcrTokenBox("Rolled oats,", NormalizedBoundingBox(0.5f, 0.1f, 0.9f, 0.2f), lineIndex = 0),
                OcrTokenBox("sugar,", NormalizedBoundingBox(0.1f, 0.2f, 0.4f, 0.3f), lineIndex = 1),
            )

        val result = StructuredLabelParser.parse("fallback ignored", ocrTokens = tokens)

        assertEquals(listOf("Rolled oats", "sugar", "salt"), result.parsedIngredients)
    }

    @Test
    fun parse_handlesEmptyWhitespaceAndMalformedInputWithoutExceptions() {
        val emptyResult = StructuredLabelParser.parse("")
        assertTrue(emptyResult.ingredientsSection.isEmpty())
        assertTrue(emptyResult.parsedIngredients.isEmpty())
        assertTrue(emptyResult.mayContainWarnings.isEmpty())
        assertTrue(emptyResult.macros.isEmpty())
        assertNull(emptyResult.servingSize)
        assertNull(emptyResult.servingsPerContainer)

        val whitespaceResult = StructuredLabelParser.parse("   \n\t  \r\n  ")
        assertTrue(whitespaceResult.ingredientsSection.isEmpty())
        assertTrue(whitespaceResult.parsedIngredients.isEmpty())

        val malformedResult = StructuredLabelParser.parse("(((,,,;;; ))) [[[ --- :: Ingredients: ")
        assertTrue(malformedResult.mayContainWarnings.isEmpty())
        assertTrue(malformedResult.macros.isEmpty())
    }
}
