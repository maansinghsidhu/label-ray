package io.appfactory.labelray.domain.engine

import io.appfactory.labelray.domain.model.DietaryPreset
import io.appfactory.labelray.domain.model.FamilyMemberProfile
import io.appfactory.labelray.domain.model.IngredientCategory
import io.appfactory.labelray.domain.model.IngredientEntry
import io.appfactory.labelray.domain.model.IngredientOrigin
import io.appfactory.labelray.domain.model.IngredientSeverity
import io.appfactory.labelray.domain.model.LabelScanAnalysis
import io.appfactory.labelray.domain.model.MatchedIngredientHighlight
import io.appfactory.labelray.domain.model.MemberTriggerHit
import io.appfactory.labelray.domain.model.NormalizedBoundingBox
import io.appfactory.labelray.domain.model.OcrTokenBox
import io.appfactory.labelray.domain.model.OverallVerdict
import io.appfactory.labelray.domain.model.ScanMode
import io.appfactory.labelray.domain.model.StructuredLabelFields
import io.appfactory.labelray.domain.model.TriggerReasonKind
import io.appfactory.labelray.domain.model.TriggerReasonToken

data class ScanMetadata(
    val detectedBarcode: String? = null,
    val knownBarcodeProductName: String? = null,
    val ocrEngineLabel: String = "Offline Analyzer",
)

/**
 * Pure-Kotlin high-speed ingredient, E-number, hidden-allergen synonym, and cosmetic INCI matcher.
 * Evaluates full OCR text or live bounding-box tokens against one or more family profiles in <3ms.
 */
class IngredientMatcher(
    entries: List<IngredientEntry>,
) {
    private data class IndexedTerm(
        val normalizedTerm: String,
        val entry: IngredientEntry,
    )

    private val indexedTerms: List<IndexedTerm> = buildIndexedTerms(entries)

    fun analyze(
        rawText: String,
        scanMode: ScanMode,
        profiles: List<FamilyMemberProfile>,
        ocrTokens: List<OcrTokenBox> = emptyList(),
        metadata: ScanMetadata = ScanMetadata(),
    ): LabelScanAnalysis {
        val activeProfiles =
            profiles.filter { it.isActive }.ifEmpty {
                listOf(FamilyMemberProfile(id = 1L, name = "Default Shopper", presets = setOf(DietaryPreset.VEGAN)))
            }
        val structured =
            StructuredLabelParser.parse(
                rawText = rawText,
                ocrTokens = ocrTokens,
                engineName = "Local Layout NER",
            )
        if (rawText.isBlank()) {
            return emptyAnalysis(scanMode, structured, metadata)
        }

        val context =
            MatchScanContext(
                normalizedFull = normalizeText(rawText),
                normalizedIngredients = normalizeText(structured.ingredientsSection),
                crossContactNormalized = structured.mayContainWarnings.joinToString(" ") { normalizeText(it) },
                normalizedTokens = ocrTokens.map { it to normalizeText(it.text) },
                scanMode = scanMode,
                profiles = activeProfiles,
            )
        val matches = collectMatchedEntries(context)
        evaluateCustomAvoidTerms(context, matches)
        return buildAnalysisResultHelper(
            AnalysisBuildInput(
                rawText = rawText,
                scanMode = scanMode,
                structured = structured,
                values = matches.values,
                metadata = metadata,
                ocrTokens = ocrTokens,
            ),
        )
    }

    private fun buildIndexedTerms(entries: List<IngredientEntry>): List<IndexedTerm> {
        val terms = mutableListOf<IndexedTerm>()
        val seenPairs = HashSet<String>()
        for (entry in entries) {
            val candidates = listOfNotNull(entry.canonicalName, entry.code) + entry.synonyms
            for (rawCandidate in candidates) {
                val norm = normalizeText(rawCandidate)
                if (norm.length >= 2 && seenPairs.add("${entry.id}|$norm")) {
                    terms += IndexedTerm(normalizedTerm = norm, entry = entry)
                }
            }
        }
        return terms.sortedByDescending { it.normalizedTerm.length }
    }

    private fun emptyAnalysis(
        scanMode: ScanMode,
        structured: StructuredLabelFields,
        metadata: ScanMetadata,
    ): LabelScanAnalysis = LabelScanAnalysis(
        rawText = "",
        scanMode = scanMode,
        overallVerdict = OverallVerdict.NEUTRAL,
        highlights = emptyList(),
        avoidCount = 0,
        ambiguousCount = 0,
        safeCount = 0,
        structuredFields = structured,
        detectedBarcode = metadata.detectedBarcode,
        knownBarcodeProductName = metadata.knownBarcodeProductName,
        ocrEngineLabel = metadata.ocrEngineLabel,
    )

    private fun collectMatchedEntries(context: MatchScanContext): LinkedHashMap<String, MatchedIngredientHighlight> {
        val matchesByEntry = linkedMapOf<String, MatchedIngredientHighlight>()
        for (indexed in indexedTerms) {
            val eligible =
                isDomainCompatibleHelper(indexed.entry.domain, context.scanMode) &&
                    !matchesByEntry.containsKey(indexed.entry.id) &&
                    containsWholePhrase(context.normalizedFull, indexed.normalizedTerm)
            if (eligible) {
                val isCrossContact =
                    context.crossContactNormalized.isNotEmpty() &&
                        containsWholePhrase(context.crossContactNormalized, indexed.normalizedTerm) &&
                        !containsWholePhrase(context.normalizedIngredients, indexed.normalizedTerm)
                val evaluation = evaluateEntryForProfiles(indexed.entry, context.profiles, isCrossContact)
                matchesByEntry[indexed.entry.id] =
                    MatchedIngredientHighlight(
                        id = indexed.entry.id,
                        matchedText = indexed.normalizedTerm,
                        canonicalName = indexed.entry.canonicalName,
                        code = indexed.entry.code,
                        severity = evaluation.severity,
                        origin = indexed.entry.origin,
                        category = indexed.entry.category,
                        plainEnglishSummary = indexed.entry.plainEnglishSummary,
                        ambiguityNote = indexed.entry.ambiguityNote,
                        synonyms = indexed.entry.synonyms,
                        triggeredReasons = evaluation.reasons,
                        triggeredMembers = evaluation.memberHits,
                        isCrossContactWarning = isCrossContact,
                        boxes = findMatchingBoxesHelper(indexed.normalizedTerm, context.normalizedTokens),
                        reasonTokens = evaluation.reasonTokens,
                    )
            }
        }
        return matchesByEntry
    }

    private fun evaluateCustomAvoidTerms(
        context: MatchScanContext,
        existing: MutableMap<String, MatchedIngredientHighlight>,
    ) {
        val termToMembers = linkedMapOf<String, MutableList<FamilyMemberProfile>>()
        for (profile in context.profiles) {
            for (custom in profile.customAvoidTerms) {
                val norm = normalizeText(custom)
                if (norm.length >= 2) {
                    termToMembers.getOrPut(norm) { mutableListOf() }.add(profile)
                }
            }
        }
        for ((normTerm, members) in termToMembers) {
            val customId = "CUSTOM_${normTerm.uppercase().replace(' ', '_')}"
            val shouldAdd =
                !existing.containsKey(customId) &&
                    containsWholePhrase(context.normalizedFull, normTerm)
            if (shouldAdd) {
                existing[customId] = buildCustomHighlight(customId, normTerm, members, context)
            }
        }
    }

    private fun buildCustomHighlight(
        customId: String,
        normTerm: String,
        members: List<FamilyMemberProfile>,
        context: MatchScanContext,
    ): MatchedIngredientHighlight {
        val isCrossContact =
            context.crossContactNormalized.isNotEmpty() &&
                containsWholePhrase(context.crossContactNormalized, normTerm)
        val displayLabel = normTerm.replaceFirstChar { it.uppercase() }
        val hits =
            members.map { member ->
                MemberTriggerHit(
                    memberName = member.name,
                    severity = IngredientSeverity.AVOID,
                    reasons = listOf("Custom Avoid List"),
                    reasonTokens = listOf(TriggerReasonToken(TriggerReasonKind.CUSTOM_AVOID_LIST)),
                )
            }
        return MatchedIngredientHighlight(
            id = customId,
            matchedText = normTerm,
            canonicalName = displayLabel,
            code = "CUSTOM",
            severity = IngredientSeverity.AVOID,
            origin = IngredientOrigin.UNKNOWN,
            category = IngredientCategory.ALLERGEN,
            plainEnglishSummary = "Matched your custom personal avoid watchword \"$displayLabel\".",
            ambiguityNote =
            if (isCrossContact) {
                "Detected inside a May Contain / cross-contact warning clause."
            } else {
                "Explicitly listed on your custom avoid list."
            },
            synonyms = emptyList(),
            triggeredReasons = listOf("Custom Watchword"),
            triggeredMembers = hits,
            isCrossContactWarning = isCrossContact,
            boxes = findMatchingBoxesHelper(normTerm, context.normalizedTokens),
            reasonTokens = listOf(TriggerReasonToken(TriggerReasonKind.CUSTOM_WATCHWORD)),
            customWatchwordTerm = displayLabel,
        )
    }

    private fun evaluateEntryForProfiles(
        entry: IngredientEntry,
        profiles: List<FamilyMemberProfile>,
        isCrossContact: Boolean,
    ): ProfileEvalResult {
        var worst = IngredientSeverity.SAFE
        val reasons = linkedSetOf<String>()
        val reasonTokens = linkedSetOf<TriggerReasonToken>()
        val memberHits = mutableListOf<MemberTriggerHit>()

        for (profile in profiles) {
            val memberResult = evaluateSingleProfile(entry, profile, isCrossContact)
            if (memberResult.severity != IngredientSeverity.SAFE) {
                memberHits +=
                    MemberTriggerHit(
                        memberName = profile.name,
                        severity = memberResult.severity,
                        reasons = memberResult.reasons,
                        reasonTokens = memberResult.reasonTokens,
                    )
                reasons.addAll(memberResult.reasons)
                reasonTokens.addAll(memberResult.reasonTokens)
                worst = minSeverityHelper(worst, memberResult.severity)
            }
        }

        if (isCrossContact && worst == IngredientSeverity.SAFE) {
            worst = IngredientSeverity.AMBIGUOUS
            reasons += "Cross-Contact Notice"
            reasonTokens += TriggerReasonToken(TriggerReasonKind.CROSS_CONTACT_NOTICE)
        }

        return ProfileEvalResult(worst, reasons.toList(), reasonTokens.toList(), memberHits)
    }

    private fun evaluateSingleProfile(
        entry: IngredientEntry,
        profile: FamilyMemberProfile,
        isCrossContact: Boolean,
    ): SingleProfileEval {
        var worst = IngredientSeverity.SAFE
        val reasons = linkedSetOf<String>()
        val reasonTokens = linkedSetOf<TriggerReasonToken>()
        for (preset in profile.presets) {
            if (entry.avoidPresets.contains(preset.id)) {
                val effective = if (isCrossContact) IngredientSeverity.AMBIGUOUS else IngredientSeverity.AVOID
                worst = minSeverityHelper(worst, effective)
                reasons += if (isCrossContact) "${preset.shortLabel} (May Contain)" else preset.shortLabel
                reasonTokens +=
                    TriggerReasonToken(
                        kind =
                        if (isCrossContact) {
                            TriggerReasonKind.PRESET_MAY_CONTAIN
                        } else {
                            TriggerReasonKind.PRESET_AVOID
                        },
                        preset = preset,
                    )
            } else if (entry.ambiguousPresets.contains(preset.id)) {
                worst = minSeverityHelper(worst, IngredientSeverity.AMBIGUOUS)
                reasons += "${preset.shortLabel} (Verify Source)"
                reasonTokens += TriggerReasonToken(TriggerReasonKind.PRESET_VERIFY_SOURCE, preset)
            }
        }
        return SingleProfileEval(worst, reasons.toList(), reasonTokens.toList())
    }

    private data class MatchScanContext(
        val normalizedFull: String,
        val normalizedIngredients: String,
        val crossContactNormalized: String,
        val normalizedTokens: List<Pair<OcrTokenBox, String>>,
        val scanMode: ScanMode,
        val profiles: List<FamilyMemberProfile>,
    )

    private data class SingleProfileEval(
        val severity: IngredientSeverity,
        val reasons: List<String>,
        val reasonTokens: List<TriggerReasonToken>,
    )

    private data class ProfileEvalResult(
        val severity: IngredientSeverity,
        val reasons: List<String>,
        val reasonTokens: List<TriggerReasonToken>,
        val memberHits: List<MemberTriggerHit>,
    )

    companion object {
        private val nonAlphaNumRegex = Regex("""[^a-z0-9]+""")
        private val eCodeSpaceRegex = Regex("""\be\s+(\d{3,4}[a-z]?)\b""")

        fun normalizeText(input: String): String {
            val lowered = input.lowercase()
            val collapsed = nonAlphaNumRegex.replace(lowered, " ").trim()
            return eCodeSpaceRegex.replace(collapsed) { match ->
                "e${match.groupValues[1]}"
            }
        }

        fun containsWholePhrase(
            haystackNormalized: String,
            needleNormalized: String,
        ): Boolean {
            if (haystackNormalized.isEmpty() || needleNormalized.isEmpty()) return false
            var startIndex = 0
            var found = false
            while (!found) {
                val idx = haystackNormalized.indexOf(needleNormalized, startIndex)
                if (idx < 0) break
                val leftOk = idx == 0 || haystackNormalized[idx - 1] == ' '
                val rightEnd = idx + needleNormalized.length
                val rightOk = rightEnd == haystackNormalized.length || haystackNormalized[rightEnd] == ' '
                if (leftOk && rightOk) {
                    found = true
                } else {
                    startIndex = idx + 1
                }
            }
            return found
        }
    }
}

private data class AnalysisBuildInput(
    val rawText: String,
    val scanMode: ScanMode,
    val structured: StructuredLabelFields,
    val values: Collection<MatchedIngredientHighlight>,
    val metadata: ScanMetadata,
    val ocrTokens: List<OcrTokenBox>,
)

private fun buildAnalysisResultHelper(input: AnalysisBuildInput): LabelScanAnalysis {
    val orderedHighlights =
        input.values.sortedWith(
            compareBy<MatchedIngredientHighlight> { severityRankHelper(it.severity) }
                .thenBy { !it.isCrossContactWarning }
                .thenBy { it.canonicalName },
        )
    val avoidCount = orderedHighlights.count { it.severity == IngredientSeverity.AVOID }
    val ambiguousCount = orderedHighlights.count { it.severity == IngredientSeverity.AMBIGUOUS }
    val safeCount = orderedHighlights.count { it.severity == IngredientSeverity.SAFE }
    val overall =
        when {
            avoidCount > 0 -> OverallVerdict.AVOID
            ambiguousCount > 0 -> OverallVerdict.CHECK
            orderedHighlights.isNotEmpty() -> OverallVerdict.SAFE
            else -> OverallVerdict.NEUTRAL
        }
    return LabelScanAnalysis(
        rawText = input.rawText,
        scanMode = input.scanMode,
        overallVerdict = overall,
        highlights = orderedHighlights,
        avoidCount = avoidCount,
        ambiguousCount = ambiguousCount,
        safeCount = safeCount,
        structuredFields = input.structured,
        detectedBarcode = input.metadata.detectedBarcode,
        knownBarcodeProductName = input.metadata.knownBarcodeProductName,
        ocrEngineLabel = input.metadata.ocrEngineLabel,
        ocrTokens = input.ocrTokens,
    )
}

private fun findMatchingBoxesHelper(
    normalizedPhrase: String,
    normalizedTokens: List<Pair<OcrTokenBox, String>>,
): List<NormalizedBoundingBox> {
    val phraseWords = normalizedPhrase.split(' ').filter { it.isNotEmpty() }
    if (normalizedTokens.isEmpty() || phraseWords.isEmpty()) return emptyList()

    return normalizedTokens
        .mapNotNull { (token, normToken) ->
            val box = token.box
            val directMatch = IngredientMatcher.containsWholePhrase(normToken, normalizedPhrase)
            val multiWordHit =
                phraseWords.size > 1 &&
                    phraseWords.any { word ->
                        word.length >= 4 && IngredientMatcher.containsWholePhrase(normToken, word)
                    }
            if (box != null && (directMatch || multiWordHit)) box else null
        }.distinct()
}

private fun isDomainCompatibleHelper(
    entryDomain: String,
    scanMode: ScanMode,
): Boolean = when (scanMode) {
    ScanMode.FOOD -> entryDomain == "FOOD" || entryDomain == "BOTH"
    ScanMode.COSMETIC_INCI -> entryDomain == "COSMETIC" || entryDomain == "BOTH"
}

private fun minSeverityHelper(
    first: IngredientSeverity,
    second: IngredientSeverity,
): IngredientSeverity = if (severityRankHelper(first) <= severityRankHelper(second)) first else second

private fun severityRankHelper(severity: IngredientSeverity): Int = when (severity) {
    IngredientSeverity.AVOID -> 0
    IngredientSeverity.AMBIGUOUS -> 1
    IngredientSeverity.SAFE -> 2
}
