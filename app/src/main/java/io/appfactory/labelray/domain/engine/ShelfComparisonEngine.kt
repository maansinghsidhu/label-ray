package io.appfactory.labelray.domain.engine

import io.appfactory.labelray.domain.model.IngredientSeverity
import io.appfactory.labelray.domain.model.LabelScanAnalysis
import kotlin.math.abs

data class MacroDelta(
    val label: String,
    val leftDisplay: String,
    val rightDisplay: String,
    val deltaLabel: String,
)

data class ShelfComparisonResult(
    val leftName: String,
    val rightName: String,
    val leftAvoidCount: Int,
    val rightAvoidCount: Int,
    val leftAmbiguousCount: Int,
    val rightAmbiguousCount: Int,
    val sharedTriggers: List<String>,
    val uniqueLeftTriggers: List<String>,
    val uniqueRightTriggers: List<String>,
    val leftCrossContact: List<String>,
    val rightCrossContact: List<String>,
    val macroDeltas: List<MacroDelta>,
    val cleanerChoiceSummary: String,
)

/**
 * Pure-Kotlin Side-by-Side Shelf A/B Comparison Engine (Pro feature).
 */
object ShelfComparisonEngine {
    fun compare(
        left: LabelScanAnalysis,
        right: LabelScanAnalysis,
        leftCustomName: String? = null,
        rightCustomName: String? = null,
    ): ShelfComparisonResult {
        val leftName = resolveProductName(left, leftCustomName, "Product A")
        val rightName = resolveProductName(right, rightCustomName, "Product B")

        val leftFlagged = flaggedNames(left)
        val rightFlagged = flaggedNames(right)

        return ShelfComparisonResult(
            leftName = leftName,
            rightName = rightName,
            leftAvoidCount = left.avoidCount,
            rightAvoidCount = right.avoidCount,
            leftAmbiguousCount = left.ambiguousCount,
            rightAmbiguousCount = right.ambiguousCount,
            sharedTriggers = (leftFlagged intersect rightFlagged).sorted(),
            uniqueLeftTriggers = (leftFlagged subtract rightFlagged).sorted(),
            uniqueRightTriggers = (rightFlagged subtract leftFlagged).sorted(),
            leftCrossContact = left.structuredFields.mayContainWarnings,
            rightCrossContact = right.structuredFields.mayContainWarnings,
            macroDeltas = buildMacroDeltas(left, right),
            cleanerChoiceSummary = buildCleanerSummary(leftName, rightName, left, right),
        )
    }

    private fun resolveProductName(
        analysis: LabelScanAnalysis,
        customName: String?,
        fallback: String,
    ): String = customName?.takeIf { it.isNotBlank() }
        ?: analysis.structuredFields.productTitleGuess
        ?: analysis.knownBarcodeProductName
        ?: fallback

    private fun flaggedNames(analysis: LabelScanAnalysis): Set<String> = analysis.highlights
        .filter { it.severity != IngredientSeverity.SAFE }
        .map { it.canonicalName }
        .toSet()

    private fun buildMacroDeltas(
        left: LabelScanAnalysis,
        right: LabelScanAnalysis,
    ): List<MacroDelta> {
        val leftMacros = left.structuredFields.macros.associateBy { it.label }
        val rightMacros = right.structuredFields.macros.associateBy { it.label }
        val allLabels = (leftMacros.keys + rightMacros.keys).distinct()
        return allLabels.map { label ->
            val l = leftMacros[label]
            val r = rightMacros[label]
            val lText = l?.let { "${it.value} ${it.unit}" } ?: "—"
            val rText = r?.let { "${it.value} ${it.unit}" } ?: "—"
            val deltaText =
                if (l?.numericValue != null && r?.numericValue != null) {
                    val diff = r.numericValue - l.numericValue
                    val formatted =
                        if (abs(diff - diff.toLong()) < 0.01) diff.toLong().toString() else "%.1f".format(diff)
                    val prefix = if (diff > 0) "+" else ""
                    "$prefix$formatted ${r.unit} (B vs A)"
                } else {
                    "N/A"
                }
            MacroDelta(label = label, leftDisplay = lText, rightDisplay = rText, deltaLabel = deltaText)
        }
    }

    private fun buildCleanerSummary(
        leftName: String,
        rightName: String,
        left: LabelScanAnalysis,
        right: LabelScanAnalysis,
    ): String = when {
        left.avoidCount < right.avoidCount ->
            "$leftName has fewer Avoid triggers (${left.avoidCount} vs ${right.avoidCount})."
        right.avoidCount < left.avoidCount ->
            "$rightName has fewer Avoid triggers (${right.avoidCount} vs ${left.avoidCount})."
        left.ambiguousCount < right.ambiguousCount ->
            "Both tie on Avoid count (${left.avoidCount}); $leftName has fewer ambiguous flags."
        right.ambiguousCount < left.ambiguousCount ->
            "Both tie on Avoid count (${right.avoidCount}); $rightName has fewer ambiguous flags."
        else ->
            "Both products carry the same Avoid (${left.avoidCount}) " +
                "and Check (${left.ambiguousCount}) counts."
    }
}
