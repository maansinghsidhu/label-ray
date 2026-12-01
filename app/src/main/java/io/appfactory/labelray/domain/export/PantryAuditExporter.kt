package io.appfactory.labelray.domain.export

import io.appfactory.labelray.domain.model.SavedScanRecord
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Generates clean offline Markdown and CSV reports for Batch Pantry Audit exports (Pro feature).
 */
object PantryAuditExporter {
    private val dateFormatter =
        DateTimeFormatter
            .ofPattern("yyyy-MM-dd HH:mm")
            .withZone(ZoneId.systemDefault())

    fun toMarkdown(
        records: List<SavedScanRecord>,
        profileSummary: String,
    ): String = buildString {
        appendLine("# LabelRay Pantry Audit Report")
        appendLine()
        appendLine("- **Active Profile Scope**: $profileSummary")
        appendLine("- **Items Audited**: ${records.size}")
        appendLine("- **Generated**: ${dateFormatter.format(Instant.now())} (100% Offline)")
        appendLine()
        appendLine(
            "> *Informational label check only — not medical advice. " +
                "Always verify physical packaging for severe allergies.*",
        )
        appendLine()
        if (records.isEmpty()) {
            appendLine("_No items selected in Pantry Audit._")
        } else {
            appendLine("| Product | Mode | Verdict | Avoid | Check | Safe | Barcode |")
            appendLine("| :--- | :--- | :--- | :---: | :---: | :---: | :--- |")
            for (item in records) {
                val safeName = sanitizeMarkdownCell(item.productName)
                val barcode = sanitizeMarkdownCell(item.barcode?.takeIf { it.isNotBlank() } ?: "—")
                val verdictCol = "${item.overallVerdict.glyph} ${item.overallVerdict.name}"
                appendLine(
                    "| $safeName | ${item.scanMode.name} | $verdictCol | " +
                        "${item.avoidCount} | ${item.ambiguousCount} | ${item.safeCount} | `$barcode` |",
                )
            }
            appendLine()
            appendLine("## Item Details")
            for (item in records) {
                appendLine()
                appendLine("### ${sanitizeMarkdownLine(item.productName)}")
                appendLine("- **Verdict**: ${item.overallVerdict.label}")
                if (!item.barcode.isNullOrBlank()) {
                    appendLine("- **Barcode**: `${sanitizeMarkdownLine(item.barcode)}`")
                }
                if (item.summaryNotes.isNotBlank()) {
                    appendLine("- **Flags**: ${sanitizeMarkdownLine(item.summaryNotes)}")
                }
                appendLine("- **Scanned Text**: ${sanitizeMarkdownLine(item.rawText).take(400)}")
            }
        }
    }

    fun toCsv(records: List<SavedScanRecord>): String = buildString {
        appendLine(
            "id,product_name,scan_mode,verdict,avoid_count," +
                "ambiguous_count,safe_count,barcode,flags,scanned_at",
        )
        for (item in records) {
            val row =
                listOf(
                    item.id.toString(),
                    csvEscape(item.productName),
                    item.scanMode.name,
                    item.overallVerdict.name,
                    item.avoidCount.toString(),
                    item.ambiguousCount.toString(),
                    item.safeCount.toString(),
                    csvEscape(item.barcode.orEmpty()),
                    csvEscape(item.summaryNotes),
                    csvEscape(dateFormatter.format(Instant.ofEpochMilli(item.createdAtEpochMs))),
                )
            appendLine(row.joinToString(","))
        }
    }

    private fun csvEscape(value: String): String {
        val cleaned = value.replace("\r", " ").replace("\n", " ")
        val sanitized =
            if (cleaned.trimStart().firstOrNull() in FORMULA_PREFIX_CHARS) {
                "'$cleaned"
            } else {
                cleaned
            }
        return "\"${sanitized.replace("\"", "\"\"")}\""
    }

    private fun sanitizeMarkdownLine(value: String): String {
        val flattened = value.replace(NEWLINE_RUN_REGEX, " ")
        return flattened.trim()
    }

    private fun sanitizeMarkdownCell(value: String): String = sanitizeMarkdownLine(value).replace("|", "\\|")

    private val FORMULA_PREFIX_CHARS = setOf('=', '+', '-', '@', '\t')
    private val NEWLINE_RUN_REGEX = Regex("""[\r\n]+""")
}
