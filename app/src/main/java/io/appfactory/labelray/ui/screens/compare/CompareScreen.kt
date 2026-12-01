package io.appfactory.labelray.ui.screens.compare

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.TableView
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.labelray.domain.engine.ShelfComparisonResult
import io.appfactory.labelray.domain.model.BarcodeMemoryRecord
import io.appfactory.labelray.domain.model.SavedScanRecord
import io.appfactory.labelray.platform.AppTier
import io.appfactory.labelray.ui.components.ProPreviewCalloutCard
import io.appfactory.labelray.ui.theme.MonoCodeStyle
import kotlinx.coroutines.delay

@Composable
fun CompareScreen(
    viewModel: CompareViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(state.exportFeedback) {
        if (state.exportFeedback != null) {
            delay(2_800)
            viewModel.dispatch(CompareAction.ClearFeedback)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().statusBarsPadding().imePadding().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { CompareHeaderSection(state, viewModel::dispatch) }

        when (state.selectedTab) {
            CompareTab.SHELF_AB -> {
                item { ShelfComparisonContent(state, viewModel::dispatch) }
            }
            CompareTab.HISTORY -> {
                item {
                    PantryAuditExportBar(
                        state = state,
                        onAction = viewModel::dispatch,
                        onExportMarkdown = { viewModel.dispatch(CompareAction.ExportMarkdown(context)) },
                        onExportCsv = { viewModel.dispatch(CompareAction.ExportCsv(context)) },
                        onExportPdf = { viewModel.dispatch(CompareAction.ExportPdf(context)) },
                    )
                }
                if (state.savedScans.isEmpty()) {
                    item {
                        EmptyVaultCard(
                            title = "No Saved Scans Yet",
                            subtitle = "Save any scanned product from Scan to build your offline pantry audit.",
                        )
                    }
                } else {
                    items(state.savedScans, key = { it.id }) { record ->
                        SavedScanCard(record, viewModel::dispatch)
                    }
                }
            }
            CompareTab.BARCODES -> {
                if (state.barcodeMemory.isEmpty()) {
                    item {
                        EmptyVaultCard(
                            title = "Local Barcode Memory Empty",
                            subtitle = "Save barcodes offline to recognize store-brand items next trip.",
                        )
                    }
                } else {
                    items(state.barcodeMemory, key = { it.barcode }) { item ->
                        BarcodeMemoryCard(item) { viewModel.dispatch(CompareAction.DeleteBarcode(item.barcode)) }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.padding(bottom = 16.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompareHeaderSection(
    state: CompareUiState,
    onAction: (CompareAction) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "Compare & Pantry Lab",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() },
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            for (tab in CompareTab.entries) {
                FilterChip(
                    selected = state.selectedTab == tab,
                    onClick = { onAction(CompareAction.SelectTab(tab)) },
                    label = { Text(tab.label) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
        state.exportFeedback?.let { feedback ->
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(feedback, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(10.dp))
            }
        }
    }
}

@Composable
private fun ShelfComparisonContent(
    state: CompareUiState,
    onAction: (CompareAction) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (state.tier != AppTier.PRO) {
            ProPreviewCalloutCard(
                featureTitle = "Side-by-Side Shelf A/B Comparison",
                featureDescription =
                "Pin two products in the grocery aisle to diff hidden allergens, May Contain " +
                    "notices, and nutrition macro deltas side by side.",
                isBillingLive = state.isBillingLive,
                onUnlockPreview = { onAction(CompareAction.UnlockProPreview) },
            )
            return
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { onAction(CompareAction.LoadDemoPair) }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Load Sample A/B Pair")
            }
            OutlinedButton(
                onClick = { onAction(CompareAction.SwapShelves) },
                enabled = state.shelfLeft != null || state.shelfRight != null,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Icon(Icons.Outlined.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Swap")
            }
        }

        val comp = state.comparison
        if (comp == null) {
            EmptyVaultCard(
                title = "Pin Two Products to Compare",
                subtitle = "Use \"Pin A\" and \"Pin B\" from the Scan screen, or tap Load Sample A/B Pair above.",
            )
        } else {
            ComparisonResultCard(comp)
        }
    }
}

@Composable
private fun ComparisonResultCard(comp: ShelfComparisonResult) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(comp.cleanerChoiceSummary, style = MaterialTheme.typography.titleMedium)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SlotHeaderBox("A", comp.leftName, comp.leftAvoidCount, comp.leftAmbiguousCount, Modifier.weight(1f))
                SlotHeaderBox("B", comp.rightName, comp.rightAvoidCount, comp.rightAmbiguousCount, Modifier.weight(1f))
            }
            HorizontalDivider()
            TriggerListSection("Shared Triggers", comp.sharedTriggers)
            TriggerListSection("Only in ${comp.leftName}", comp.uniqueLeftTriggers)
            TriggerListSection("Only in ${comp.rightName}", comp.uniqueRightTriggers)
            if (comp.macroDeltas.isNotEmpty()) {
                HorizontalDivider()
                Text("Nutrition Macro Deltas", style = MaterialTheme.typography.titleSmall)
                for (delta in comp.macroDeltas) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            delta.label,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            "${delta.leftDisplay} → ${delta.rightDisplay}",
                            style = MonoCodeStyle,
                            modifier = Modifier.weight(1.3f),
                        )
                        Text(delta.deltaLabel, style = MonoCodeStyle)
                    }
                }
            }
        }
    }
}

@Composable
private fun SlotHeaderBox(
    slot: String,
    name: String,
    avoidCount: Int,
    checkCount: Int,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.small,
        modifier =
        modifier.semantics(mergeDescendants = true) {
            contentDescription = "Slot $slot, $name: $avoidCount avoid, $checkCount check"
        },
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Slot $slot", style = MonoCodeStyle, color = MaterialTheme.colorScheme.primary)
            Text(name, style = MaterialTheme.typography.titleSmall, maxLines = 2)
            Text(
                text = "▲$avoidCount  ◆$checkCount",
                style = MonoCodeStyle,
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
    }
}

@Composable
private fun TriggerListSection(
    title: String,
    items: List<String>,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge)
        Text(
            text = if (items.isEmpty()) "None" else items.joinToString(", "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PantryAuditExportBar(
    state: CompareUiState,
    onAction: (CompareAction) -> Unit,
    onExportMarkdown: () -> Unit,
    onExportCsv: () -> Unit,
    onExportPdf: () -> Unit,
) {
    if (state.tier != AppTier.PRO) {
        ProPreviewCalloutCard(
            featureTitle = "Batch Pantry Audit Export",
            featureDescription =
            "Export selected pantry items offline to Markdown, CSV spreadsheets, or printable PDF reports.",
            isBillingLive = state.isBillingLive,
            onUnlockPreview = { onAction(CompareAction.UnlockProPreview) },
        )
        return
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Batch Pantry Audit (${state.pantryAuditItems.size} marked / ${state.savedScans.size} total)",
                style = MaterialTheme.typography.titleSmall,
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onExportMarkdown,
                    enabled = state.savedScans.isNotEmpty(),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Markdown")
                }
                OutlinedButton(
                    onClick = onExportCsv,
                    enabled = state.savedScans.isNotEmpty(),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Outlined.TableView, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("CSV")
                }
                Button(
                    onClick = onExportPdf,
                    enabled = state.savedScans.isNotEmpty(),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Printable PDF")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SavedScanCard(
    record: SavedScanRecord,
    onAction: (CompareAction) -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(record.productName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Text(
                    text = "${record.overallVerdict.glyph} ▲${record.avoidCount} ◆${record.ambiguousCount}",
                    style = MonoCodeStyle,
                    modifier =
                    Modifier.semantics {
                        contentDescription =
                            "${record.overallVerdict.label}: ${record.avoidCount} avoid, ${record.ambiguousCount} check"
                    },
                )
            }
            if (record.summaryNotes.isNotBlank()) {
                Text(
                    record.summaryNotes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    TextButton(
                        onClick = { onAction(CompareAction.AssignScanToShelf(record, isSlotA = true)) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text("Load A") }
                    TextButton(
                        onClick = { onAction(CompareAction.AssignScanToShelf(record, isSlotA = false)) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text("Load B") }
                    FilterChip(
                        selected = record.isInPantryAudit,
                        onClick = { onAction(CompareAction.TogglePantryAudit(record.id, !record.isInPantryAudit)) },
                        label = { Text("Audit") },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
                IconButton(
                    onClick = { onAction(CompareAction.DeleteScan(record.id)) },
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete saved scan: ${record.productName}",
                    )
                }
            }
        }
    }
}

@Composable
private fun BarcodeMemoryCard(
    record: BarcodeMemoryRecord,
    onDelete: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(record.productName, style = MaterialTheme.typography.titleSmall)
                Text(
                    "${record.barcode} • ${record.lastVerdict.glyph} ${record.lastVerdict.name}",
                    style = MonoCodeStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete saved barcode: ${record.productName}",
                )
            }
        }
    }
}

@Composable
private fun EmptyVaultCard(
    title: String,
    subtitle: String,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
