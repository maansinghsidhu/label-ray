package io.appfactory.labelray.domain.engine

import io.appfactory.labelray.domain.model.MacroField
import io.appfactory.labelray.domain.model.OcrTokenBox
import io.appfactory.labelray.domain.model.StructuredLabelFields

/**
 * On-device layout-aware structured label parser (local NER & lexical grammar).
 * Extracts Ingredients, "May Contain" cross-contact warnings, Serving Size, and Macros
 * from live OCR blocks or pasted/shared product text without network access.
 */
object StructuredLabelParser {
    private val ingredientsHeaderRegex =
        Regex("""(?i)\b(?:ingredients?|inci|active\s+ingredients?)\s*[:\-]\s*(.+)""")

    private val mayContainRegex =
        Regex(
            """(?is)\b(?:may\s+contain(?:\s+traces\s+of)?|contains\s+traces\s+of|""" +
                """processed\s+in\s+a\s+facility(?:\s+that\s+(?:also\s+)?(?:processes|handles))?|""" +
                """manufactured\s+on\s+shared\s+equipment(?:\s+with)?|shared\s+equipment\s+with|""" +
                """traces\s+of)\s*[:\-]?\s*([^.\n;]+)""",
        )

    private val containsHeaderRegex =
        Regex("""(?is)(?<!may\s)\bcontains\s*[:\-]\s*([^.\n;]+)""")

    private val servingSizeRegex =
        Regex("""(?im)\bserving\s*size\s*[:\-]?\s*([^\n]+)""")

    private val servingsPerRegex =
        Regex("""(?im)\bservings?\s+per\s+container\s*[:\-]?\s*([~approx.\s\d./]+)""")

    private val macroPatterns =
        listOf(
            MacroPattern("Calories", Regex("""(?im)\bcalories\s*[:\-]?\s*(\d+(?:\.\d+)?)\s*(kcal)?\b"""), "kcal"),
            MacroPattern("Total Fat", Regex("""(?im)\btotal\s+fat\s*[:\-]?\s*(\d+(?:\.\d+)?)\s*(g|mg)\b"""), "g"),
            MacroPattern("Sat. Fat", Regex("""(?im)\bsaturated\s+fat\s*[:\-]?\s*(\d+(?:\.\d+)?)\s*(g|mg)\b"""), "g"),
            MacroPattern("Trans Fat", Regex("""(?im)\btrans\s+fat\s*[:\-]?\s*(\d+(?:\.\d+)?)\s*(g|mg)\b"""), "g"),
            MacroPattern("Sodium", Regex("""(?im)\bsodium\s*[:\-]?\s*(\d+(?:\.\d+)?)\s*(mg|g)\b"""), "mg"),
            MacroPattern(
                "Total Carbs",
                Regex("""(?im)\btotal\s+carb(?:ohydrate)?s?\s*[:\-]?\s*(\d+(?:\.\d+)?)\s*(g|mg)\b"""),
                "g",
            ),
            MacroPattern("Fiber", Regex("""(?im)\bdietary\s+fiber\s*[:\-]?\s*(\d+(?:\.\d+)?)\s*(g)\b"""), "g"),
            MacroPattern(
                "Sugars",
                Regex("""(?im)\b(?:total\s+)?sugars?\s*[:\-]?\s*(\d+(?:\.\d+)?)\s*(g)\b"""),
                "g",
            ),
            MacroPattern(
                "Added Sugars",
                Regex("""(?im)\bincludes?\s*(\d+(?:\.\d+)?)\s*(g)\s+added\s+sugars?\b"""),
                "g",
            ),
            MacroPattern("Protein", Regex("""(?im)\bprotein\s*[:\-]?\s*(\d+(?:\.\d+)?)\s*(g)\b"""), "g"),
        )

    fun parse(
        rawText: String,
        ocrTokens: List<OcrTokenBox> = emptyList(),
        engineName: String = "Local Layout NER",
    ): StructuredLabelFields {
        val cleaned = rawText.replace("\r\n", "\n").trim()
        if (cleaned.isEmpty()) {
            return StructuredLabelFields(parserEngineName = engineName)
        }

        val orderedLines = reconstructLines(cleaned, ocrTokens)
        val joined = orderedLines.joinToString("\n")
        val ingredientsText = extractIngredientsSection(joined, orderedLines)

        val macros =
            macroPatterns.mapNotNull { pattern ->
                val match = pattern.regex.find(joined) ?: return@mapNotNull null
                val rawNum = match.groupValues.getOrNull(1)?.trim().orEmpty()
                if (rawNum.isEmpty()) return@mapNotNull null
                val parsedUnit = match.groupValues.getOrNull(2)?.trim().orEmpty().ifEmpty { pattern.defaultUnit }
                MacroField(
                    label = pattern.label,
                    value = rawNum,
                    unit = parsedUnit,
                    numericValue = rawNum.toDoubleOrNull(),
                )
            }

        val fallbackLines = cleaned.lines().map { it.trim() }.filter { it.isNotEmpty() }
        return StructuredLabelFields(
            productTitleGuess = extractTitleGuess(fallbackLines),
            ingredientsSection = ingredientsText,
            parsedIngredients = splitTopLevelIngredients(ingredientsText),
            mayContainWarnings = extractCrossContactWarnings(joined),
            servingSize = servingSizeRegex.find(joined)?.groupValues?.getOrNull(1)?.trim(),
            servingsPerContainer = servingsPerRegex.find(joined)?.groupValues?.getOrNull(1)?.trim(),
            macros = macros,
            parserEngineName = engineName,
        )
    }

    private fun reconstructLines(
        fallbackText: String,
        ocrTokens: List<OcrTokenBox>,
    ): List<String> {
        if (ocrTokens.isEmpty()) {
            return fallbackText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        }
        return ocrTokens
            .groupBy { it.lineIndex }
            .toSortedMap()
            .values
            .map { lineTokens ->
                lineTokens
                    .sortedBy { it.box?.left ?: 0f }
                    .joinToString(" ") { it.text.trim() }
                    .trim()
            }.filter { it.isNotEmpty() }
    }

    private fun extractTitleGuess(lines: List<String>): String? {
        val first = lines.firstOrNull() ?: return null
        val looksLikeHeader =
            first.length in 3..54 &&
                !first.contains(',') &&
                !first.contains("ingredients", ignoreCase = true) &&
                !first.contains("nutrition facts", ignoreCase = true) &&
                !first.contains("may contain", ignoreCase = true) &&
                !first.startsWith("inci", ignoreCase = true)
        return if (looksLikeHeader) first else null
    }

    private fun extractCrossContactWarnings(text: String): List<String> {
        val warnings = linkedSetOf<String>()
        mayContainRegex.findAll(text).forEach { match ->
            val captured = match.value.trim().trimEnd('.', ';')
            if (captured.isNotBlank()) warnings += captured
        }
        containsHeaderRegex.findAll(text).forEach { match ->
            val captured = match.value.trim().trimEnd('.', ';')
            if (captured.isNotBlank()) warnings += captured
        }
        return warnings.toList()
    }

    private fun extractIngredientsSection(
        fullText: String,
        lines: List<String>,
    ): String {
        val startIndex =
            lines.indexOfFirst { line ->
                ingredientsHeaderRegex.containsMatchIn(line) ||
                    line.trim().startsWith("ingredients", ignoreCase = true) ||
                    line.trim().startsWith("inci", ignoreCase = true)
            }
        if (startIndex >= 0) {
            val collected = mutableListOf<String>()
            for (i in startIndex until lines.size) {
                val line = lines[i]
                if (i > startIndex && isNonIngredientBoundary(line)) break
                val stripped =
                    if (i == startIndex) {
                        ingredientsHeaderRegex.find(line)?.groupValues?.getOrNull(1)?.trim()
                            ?: line.substringAfter(":", line).trim()
                    } else {
                        line
                    }
                if (stripped.isNotBlank()) collected += stripped
            }
            val combined = collected.joinToString(" ").trim()
            if (combined.isNotBlank()) return combined
        }

        val nonNutrition = lines.filterNot { isNonIngredientBoundary(it) }.joinToString(" ").trim()
        return nonNutrition.ifEmpty { fullText }
    }

    private fun isNonIngredientBoundary(line: String): Boolean {
        val lower = line.lowercase()
        return lower.startsWith("nutrition facts") ||
            lower.startsWith("serving size") ||
            lower.startsWith("servings per") ||
            lower.startsWith("calories") ||
            lower.startsWith("may contain") ||
            lower.startsWith("manufactured in") ||
            lower.startsWith("processed in") ||
            lower.startsWith("contains traces") ||
            lower.startsWith("distributed by")
    }

    internal fun splitTopLevelIngredients(section: String): List<String> {
        if (section.isBlank()) return emptyList()
        val items = mutableListOf<String>()
        val current = StringBuilder()
        var depth = 0
        for (ch in section) {
            depth = consumeSplitChar(ch, depth, current, items)
        }
        flushSegment(current, items)
        return items
    }

    private fun consumeSplitChar(
        ch: Char,
        depth: Int,
        current: StringBuilder,
        items: MutableList<String>,
    ): Int = when {
        ch == '(' || ch == '[' -> {
            current.append(ch)
            depth + 1
        }
        ch == ')' || ch == ']' -> {
            current.append(ch)
            if (depth > 0) depth - 1 else 0
        }
        (ch == ',' || ch == ';') && depth == 0 -> {
            flushSegment(current, items)
            depth
        }
        else -> {
            current.append(ch)
            depth
        }
    }

    private fun flushSegment(
        current: StringBuilder,
        items: MutableList<String>,
    ) {
        val candidate = current.toString().trim().trimEnd('.')
        if (candidate.isNotBlank()) items += candidate
        current.clear()
    }

    private data class MacroPattern(
        val label: String,
        val regex: Regex,
        val defaultUnit: String,
    )
}
