package io.appfactory.labelray.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.appfactory.labelray.R
import io.appfactory.labelray.domain.model.LabelScanAnalysis
import io.appfactory.labelray.domain.model.MatchedIngredientHighlight
import io.appfactory.labelray.domain.model.StructuredLabelFields
import io.appfactory.labelray.platform.AppTier
import io.appfactory.labelray.ui.theme.LabelRayTheme
import io.appfactory.labelray.ui.theme.MonoCodeStyle

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun IngredientDetailSheet(
    highlight: MatchedIngredientHighlight,
    tier: AppTier,
    isBillingLive: Boolean,
    onUnlockProPreview: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier =
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IngredientHeaderRow(highlight)
            if (highlight.triggeredReasons.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    for (reason in highlight.triggeredReasons) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = MaterialTheme.shapes.extraSmall,
                        ) {
                            Text(
                                text = reason,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
            if (highlight.triggeredMembers.isNotEmpty()) {
                ProfileTriggersCard(highlight)
            }
            if (tier == AppTier.PRO) {
                ProChemicalExplainerCard(highlight)
            } else {
                Text(highlight.plainEnglishSummary, style = MaterialTheme.typography.bodyMedium)
                ProPreviewCalloutCard(
                    featureTitle = stringResource(R.string.inspector_pro_explainer_title),
                    featureDescription = stringResource(R.string.inspector_pro_explainer_desc),
                    isBillingLive = isBillingLive,
                    onUnlockPreview = onUnlockProPreview,
                )
            }
            Text(
                text = stringResource(R.string.disclaimer_sheet),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun IngredientHeaderRow(highlight: MatchedIngredientHighlight) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = highlight.canonicalName,
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            if (!highlight.code.isNullOrBlank()) {
                Text(
                    text =
                    stringResource(
                        R.string.ingredient_code_category_format,
                        highlight.code,
                        stringResource(highlight.category.labelRes),
                    ),
                    style = MonoCodeStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        SeverityBadge(severity = highlight.severity, isCrossContact = highlight.isCrossContactWarning)
    }
}

@Composable
private fun ProfileTriggersCard(highlight: MatchedIngredientHighlight) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.inspector_family_triggers_title), style = MaterialTheme.typography.titleSmall)
            for (member in highlight.triggeredMembers) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text =
                        stringResource(
                            R.string.member_triggers_row_format,
                            member.memberName,
                            member.reasons.joinToString(", "),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                    )
                    SeverityBadge(severity = member.severity)
                }
            }
        }
    }
}

@Composable
private fun ProChemicalExplainerCard(highlight: MatchedIngredientHighlight) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.inspector_origin_explainer_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = stringResource(R.string.origin_label_format, stringResource(highlight.origin.labelRes)),
                style = MonoCodeStyle,
                color = MaterialTheme.colorScheme.secondary,
            )
            Text(highlight.plainEnglishSummary, style = MaterialTheme.typography.bodyMedium)
            if (highlight.ambiguityNote.isNotBlank()) {
                HorizontalDivider()
                Text(stringResource(R.string.inspector_ambiguity_title), style = MaterialTheme.typography.labelLarge)
                Text(
                    highlight.ambiguityNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (highlight.synonyms.isNotEmpty()) {
                HorizontalDivider()
                Text(stringResource(R.string.inspector_synonyms_title), style = MaterialTheme.typography.labelLarge)
                Text(
                    highlight.synonyms.joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StructuredLabelSheet(
    analysis: LabelScanAnalysis,
    tier: AppTier,
    isBillingLive: Boolean,
    onUnlockProPreview: () -> Unit,
    onSelectHighlight: (MatchedIngredientHighlight) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val structured = analysis.structuredFields

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier =
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text =
                structured.productTitleGuess
                    ?: analysis.knownBarcodeProductName
                    ?: stringResource(R.string.inspector_label_breakdown_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            VerdictSummaryBanner(
                verdict = analysis.overallVerdict,
                avoidCount = analysis.avoidCount,
                ambiguousCount = analysis.ambiguousCount,
                safeCount = analysis.safeCount,
            )

            if (tier == AppTier.PRO) {
                StructuredProSections(structured)
            } else {
                ProPreviewCalloutCard(
                    featureTitle = stringResource(R.string.inspector_structured_pro_title),
                    featureDescription = stringResource(R.string.inspector_structured_pro_desc),
                    isBillingLive = isBillingLive,
                    onUnlockPreview = onUnlockProPreview,
                )
            }

            if (analysis.highlights.isNotEmpty()) {
                MatchedHighlightsList(analysis.highlights, onSelectHighlight)
            }

            Text(
                text = stringResource(R.string.disclaimer_sheet),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StructuredProSections(structured: StructuredLabelFields) {
    val semantic = LabelRayTheme.semantic
    if (structured.mayContainWarnings.isNotEmpty()) {
        Surface(
            color = semantic.ambiguousContainer,
            contentColor = semantic.onAmbiguousContainer,
            shape = MaterialTheme.shapes.small,
            border = BorderStroke(1.dp, semantic.ambiguous.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(R.string.inspector_cross_contact_warnings_title),
                    style = MaterialTheme.typography.titleSmall,
                )
                for (warn in structured.mayContainWarnings) {
                    Text("• $warn", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }

    if (structured.servingSize != null || structured.macros.isNotEmpty()) {
        StructuredMacrosCard(structured)
    }

    if (structured.parsedIngredients.isNotEmpty()) {
        Text(
            stringResource(R.string.parsed_ingredients_count, structured.parsedIngredients.size),
            style = MaterialTheme.typography.titleSmall,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            for (item in structured.parsedIngredients.take(80)) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = MaterialTheme.shapes.extraSmall,
                ) {
                    Text(
                        item,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    )
                }
            }
        }
        if (structured.parsedIngredients.size > 80) {
            Text(
                text = stringResource(R.string.parsed_ingredients_truncated, structured.parsedIngredients.size),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StructuredMacrosCard(structured: StructuredLabelFields) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                stringResource(R.string.structured_serving_macros_title, structured.parserEngineName),
                style = MaterialTheme.typography.titleSmall,
            )
            structured.servingSize?.let {
                Text(stringResource(R.string.serving_size_format, it), style = MonoCodeStyle)
            }
            structured.servingsPerContainer?.let {
                Text(stringResource(R.string.servings_per_container_format, it), style = MonoCodeStyle)
            }
            if (structured.macros.isNotEmpty()) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (macro in structured.macros) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = MaterialTheme.shapes.extraSmall,
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                Text(macro.label, style = MaterialTheme.typography.labelMedium)
                                Text("${macro.value} ${macro.unit}", style = MonoCodeStyle)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MatchedHighlightsList(
    highlights: List<MatchedIngredientHighlight>,
    onSelectHighlight: (MatchedIngredientHighlight) -> Unit,
) {
    Text(
        stringResource(R.string.matched_ingredients_count, highlights.size),
        style = MaterialTheme.typography.titleSmall,
    )
    for (highlight in highlights) {
        Surface(
            onClick = { onSelectHighlight(highlight) },
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = MaterialTheme.shapes.small,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(highlight.canonicalName, style = MaterialTheme.typography.titleSmall)
                    Text(
                        text =
                        highlight.triggeredReasons
                            .ifEmpty { listOf(stringResource(highlight.origin.labelRes)) }
                            .joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                SeverityBadge(severity = highlight.severity, isCrossContact = highlight.isCrossContactWarning)
            }
        }
    }
}
