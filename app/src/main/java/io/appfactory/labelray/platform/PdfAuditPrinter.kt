package io.appfactory.labelray.platform

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import io.appfactory.labelray.domain.model.OverallVerdict
import io.appfactory.labelray.domain.model.SavedScanRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.charset.StandardCharsets

private const val PAGE_WIDTH = 595
private const val PAGE_HEIGHT = 842
private const val MARGIN = 40f

/**
 * Generates printable offline PDF Pantry Audit reports using Android's native [PdfDocument]
 * (with a valid multi-page pure-Kotlin PDF-1.4 fallback when native graphics are unavailable).
 */
object PdfAuditPrinter {
    private data class AuditPdfPaints(
        val title: Paint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#111A16")
                textSize = 18f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            },
        val subtitle: Paint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#45544D")
                textSize = 10.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            },
        val cardFill: Paint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FAF8F3")
                style = Paint.Style.FILL
            },
        val border: Paint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#D6D0C0")
                style = Paint.Style.STROKE
                strokeWidth = 1f
            },
    )

    suspend fun writeAuditPdf(
        context: Context,
        records: List<SavedScanRecord>,
        profileScope: String,
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outFile = File(dir, "labelray-pantry-audit.pdf")
        val useNativePdf =
            !Build.FINGERPRINT.contains("robolectric", ignoreCase = true) &&
                tryWriteNativePdf(outFile, records, profileScope)
        if (!useNativePdf) {
            writeFallbackAuditPdf(outFile, records, profileScope)
        }
        outFile
    }

    private fun tryWriteNativePdf(
        outFile: File,
        records: List<SavedScanRecord>,
        profileScope: String,
    ): Boolean {
        val tempFile = File(outFile.parentFile, "${outFile.name}.tmp")
        return try {
            val doc = PdfDocument()
            try {
                renderPages(doc, records, profileScope)
                FileOutputStream(tempFile).use { stream -> doc.writeTo(stream) }
            } finally {
                runCatching { doc.close() }
            }
            if (outFile.exists()) outFile.delete()
            val moved =
                tempFile.renameTo(outFile) ||
                    runCatching {
                        tempFile.copyTo(outFile, overwrite = true)
                        tempFile.delete()
                        true
                    }.getOrDefault(false)
            if (!moved) {
                runCatching { tempFile.delete() }
            }
            moved
        } catch (_: IllegalStateException) {
            runCatching { tempFile.delete() }
            false
        } catch (_: UnsatisfiedLinkError) {
            runCatching { tempFile.delete() }
            false
        } catch (_: IOException) {
            runCatching { tempFile.delete() }
            false
        } catch (_: RuntimeException) {
            runCatching { tempFile.delete() }
            false
        }
    }

    private fun renderPages(
        doc: PdfDocument,
        records: List<SavedScanRecord>,
        profileScope: String,
    ) {
        val paints = AuditPdfPaints()
        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas
        var y = drawHeader(canvas, paints, profileScope, records.size)

        val itemsToRender = fallbackAuditItems(records)
        for (item in itemsToRender) {
            if (y > PAGE_HEIGHT - 120f) {
                doc.finishPage(page)
                pageNumber++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = MARGIN + 16f
            }
            y = drawRecordCard(canvas, item, y, paints)
        }

        doc.finishPage(page)
    }

    private fun drawHeader(
        canvas: Canvas,
        paints: AuditPdfPaints,
        profileScope: String,
        itemCount: Int,
    ): Float {
        val maxTextWidth = PAGE_WIDTH - (MARGIN * 2f)
        canvas.drawText("LabelRay — Offline Pantry Audit", MARGIN, MARGIN + 16f, paints.title)
        val scopeLine =
            ellipsizeToWidth(
                raw = "Profile Scope: $profileScope   •   Items: $itemCount",
                paint = paints.subtitle,
                maxWidth = maxTextWidth,
            )
        canvas.drawText(scopeLine, MARGIN, MARGIN + 36f, paints.subtitle)
        val disclaimerLine =
            ellipsizeToWidth(
                raw =
                "Informational check only — not medical advice. " +
                    "Verify physical packaging for severe allergies.",
                paint = paints.subtitle,
                maxWidth = maxTextWidth,
            )
        canvas.drawText(disclaimerLine, MARGIN, MARGIN + 52f, paints.subtitle)
        return MARGIN + 72f
    }

    private fun drawRecordCard(
        canvas: Canvas,
        item: SavedScanRecord,
        startY: Float,
        paints: AuditPdfPaints,
    ): Float {
        val cardHeight = 78f
        val innerWidth = PAGE_WIDTH - (MARGIN * 2f) - 24f
        canvas.drawRoundRect(MARGIN, startY, PAGE_WIDTH - MARGIN, startY + cardHeight, 10f, 10f, paints.cardFill)
        canvas.drawRoundRect(MARGIN, startY, PAGE_WIDTH - MARGIN, startY + cardHeight, 10f, 10f, paints.border)

        val itemTitlePaint = Paint(paints.title).apply { textSize = 12.5f }
        val titleText = ellipsizeToWidth(item.productName, itemTitlePaint, innerWidth)
        canvas.drawText(titleText, MARGIN + 12f, startY + 20f, itemTitlePaint)

        val verdictPaint =
            Paint(paints.subtitle).apply {
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                color =
                    when (item.overallVerdict) {
                        OverallVerdict.AVOID -> Color.parseColor("#DC2626")
                        OverallVerdict.CHECK -> Color.parseColor("#D97706")
                        OverallVerdict.SAFE -> Color.parseColor("#15803D")
                        OverallVerdict.NEUTRAL -> Color.parseColor("#45544D")
                    }
            }
        val counters =
            "${item.overallVerdict.glyph} ${item.overallVerdict.name}  |  " +
                "Avoid:${item.avoidCount} Check:${item.ambiguousCount} Safe:${item.safeCount}"
        val countersText = ellipsizeToWidth(counters, verdictPaint, innerWidth)
        canvas.drawText(countersText, MARGIN + 12f, startY + 38f, verdictPaint)

        val summary = item.summaryNotes.ifBlank { item.rawText.replace("\n", " ") }
        val summaryText = ellipsizeToWidth(summary, paints.subtitle, innerWidth)
        canvas.drawText(summaryText, MARGIN + 12f, startY + 58f, paints.subtitle)
        return startY + cardHeight + 12f
    }

    private fun ellipsizeToWidth(
        raw: String,
        paint: Paint,
        maxWidth: Float,
    ): String {
        val clean = sanitizeControlChars(raw)
        if (clean.isEmpty() || maxWidth <= 0f) return clean
        val count = paint.breakText(clean, true, maxWidth, null)
        return if (count >= clean.length) {
            clean
        } else {
            val clipped = clean.take((count - 1).coerceAtLeast(1)).trimEnd()
            "$clipped…"
        }
    }
}

private fun fallbackAuditItems(records: List<SavedScanRecord>): List<SavedScanRecord> = records.ifEmpty {
    listOf(
        SavedScanRecord(
            productName = "No Pantry Audit Items Selected",
            overallVerdict = OverallVerdict.NEUTRAL,
            avoidCount = 0,
            ambiguousCount = 0,
            safeCount = 0,
            rawText = "Add scanned labels to Pantry Audit from Compare & Pantry.",
        ),
    )
}

private fun sanitizeControlChars(raw: String): String = raw.replace(Regex("""[\u0000-\u001F\u007F]"""), " ").trim()

private fun writeFallbackAuditPdf(
    outFile: File,
    records: List<SavedScanRecord>,
    profileScope: String,
) {
    val lines = mutableListOf<String>()
    lines += "LabelRay - Offline Pantry Audit"
    lines += sanitizeControlChars("Profile Scope: $profileScope | Items: ${records.size}").take(84)
    lines += "Informational check only - verify physical packaging for severe allergies."
    lines += ""
    for (item in fallbackAuditItems(records)) {
        val title = sanitizeControlChars(item.productName).take(64)
        val counts = "Avoid:${item.avoidCount} Check:${item.ambiguousCount} Safe:${item.safeCount}"
        val status = "${item.overallVerdict.name} | $counts"
        val summary = sanitizeControlChars(item.summaryNotes.ifBlank { item.rawText }).take(80)
        lines += "$title [$status]"
        if (summary.isNotEmpty()) lines += "  $summary"
    }
    val pages = lines.chunked(38).ifEmpty { listOf(listOf("LabelRay - Offline Pantry Audit")) }
    writeMinimalPdfDocument(outFile, pages)
}

private fun writeMinimalPdfDocument(
    outFile: File,
    pages: List<List<String>>,
) {
    val out = ByteArrayOutputStream()
    val offsets = mutableListOf<Int>()
    out.write("%PDF-1.4\n".toByteArray(StandardCharsets.ISO_8859_1))

    val pageCount = pages.size
    val firstPageObj = 4
    val kids = (0 until pageCount).joinToString(" ") { "${firstPageObj + it * 2} 0 R" }

    offsets += out.size()
    out.write("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n".toByteArray(StandardCharsets.ISO_8859_1))
    offsets += out.size()
    out.write(
        "2 0 obj\n<< /Type /Pages /Kids [$kids] /Count $pageCount >>\nendobj\n"
            .toByteArray(StandardCharsets.ISO_8859_1),
    )
    offsets += out.size()
    out.write(
        "3 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n"
            .toByteArray(StandardCharsets.ISO_8859_1),
    )

    appendFallbackPages(out, offsets, pages, firstPageObj)
    val xrefOffset = out.size()
    val footer = buildXrefTrailer(offsets, xrefOffset)
    out.write(footer.toByteArray(StandardCharsets.ISO_8859_1))
    FileOutputStream(outFile).use { stream -> stream.write(out.toByteArray()) }
}

private fun appendFallbackPages(
    out: ByteArrayOutputStream,
    offsets: MutableList<Int>,
    pages: List<List<String>>,
    firstPageObj: Int,
) {
    for ((idx, lines) in pages.withIndex()) {
        val pageObjId = firstPageObj + idx * 2
        val contentObjId = pageObjId + 1
        val content =
            buildString {
                append("BT\n/F1 11 Tf\n")
                var y = 792
                for (line in lines.take(40)) {
                    val ascii =
                        line
                            .replace("▲", "[AVOID]")
                            .replace("◆", "[CHECK]")
                            .replace("●", "[SAFE]")
                            .replace("○", "[SCAN]")
                            .replace("⚠", "[WARN]")
                            .replace("—", "-")
                            .replace("•", "*")
                    val escaped = ascii.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)")
                    append("1 0 0 1 40 $y Tm ($escaped) Tj\n")
                    y -= 18
                }
                append("ET")
            }.toByteArray(StandardCharsets.ISO_8859_1)

        offsets += out.size()
        out.write(
            (
                "$pageObjId 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] " +
                    "/Resources << /Font << /F1 3 0 R >> >> /Contents $contentObjId 0 R >>\nendobj\n"
                ).toByteArray(StandardCharsets.ISO_8859_1),
        )
        offsets += out.size()
        val streamHeader = "$contentObjId 0 obj\n<< /Length ${content.size} >>\nstream\n"
        out.write(streamHeader.toByteArray(StandardCharsets.ISO_8859_1))
        out.write(content)
        out.write("\nendstream\nendobj\n".toByteArray(StandardCharsets.ISO_8859_1))
    }
}

private fun buildXrefTrailer(
    offsets: List<Int>,
    xrefOffset: Int,
): String = buildString {
    append("xref\n0 ${offsets.size + 1}\n0000000000 65535 f \n")
    for (offset in offsets) {
        append("%010d 00000 n \n".format(offset))
    }
    append("trailer\n<< /Size ${offsets.size + 1} /Root 1 0 R >>\nstartxref\n$xrefOffset\n%%EOF\n")
}
