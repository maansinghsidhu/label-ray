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
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.TableView
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.labelray.R
import io.appfactory.labelray.domain.engine.ComparisonSummaryKind
import io.appfactory.labelray.domain.engine.ShelfComparisonResult
import io.appfactory.labelray.domain.model.BarcodeMemoryRecord
import io.appfactory.labelray.domain.model.SavedScanRecord
import io.appfactory.labelray.platform.AppTier
import io.appfactory.labelray.ui.components.ProPreviewCalloutCard
import io.appfactory.labelray.ui.components.localizedMacroLabel
import io.appfactory.labelray.ui.theme.MonoCodeStyle
import kotlinx.coroutines.delay

@Composable
fun CompareScreen(
    viewModel: CompareViewModel,
    onExploreProPlans: () -> Unit = { viewModel.dispatch(CompareAction.UnlockProPreview) },
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var pendingDeleteScanId by rememberSaveable { mutableStateOf<Long?>(null) }
    var pendingDeleteBarcodeId by rememberSaveable { mutableStateOf<String?>(null) }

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
                item { ShelfComparisonContent(state, viewModel::dispatch, onExploreProPlans) }
            }
            CompareTab.HISTORY -> {
                item {
                    PantryAuditExportBar(
                        state = state,
                        onExploreProPlans = onExploreProPlans,
                        onExportMarkdown = { viewModel.dispatch(CompareAction.ExportMarkdown(context)) },
                        onExportCsv = { viewModel.dispatch(CompareAction.ExportCsv(context)) },
                        onExportPdf = { viewModel.dispatch(CompareAction.ExportPdf(context)) },
                    )
                }
                if (state.savedScans.isEmpty()) {
                    item {
                        EmptyVaultCard(
                            icon = Icons.Outlined.Inventory2,
                            title = stringResource(R.string.compare_empty_history_title),
                            subtitle = stringResource(R.string.compare_empty_history_subtitle),
                        )
                    }
                } else {
                    items(state.savedScans, key = { it.id }) { record ->
                        SavedScanCard(
                            record = record,
                            onAction = viewModel::dispatch,
                            onRequestDelete = { pendingDeleteScanId = record.id },
                        )
                    }
                }
            }
            CompareTab.BARCODES -> {
                if (state.barcodeMemory.isEmpty()) {
                    item {
                        EmptyVaultCard(
                            icon = Icons.Outlined.QrCode2,
                            title = stringResource(R.string.compare_empty_barcodes_title),
                            subtitle = stringResource(R.string.compare_empty_barcodes_subtitle),
                        )
                    }
                } else {
                    items(state.barcodeMemory, key = { it.barcode }) { item ->
                        BarcodeMemoryCard(item) { pendingDeleteBarcodeId = item.barcode }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.padding(bottom = 16.dp)) }
    }

    CompareDialogsHost(
        state = state,
        pendingDeleteScanId = pendingDeleteScanId,
        pendingDeleteBarcodeId = pendingDeleteBarcodeId,
        onAction = viewModel::dispatch,
        onDismissScan = { pendingDeleteScanId = null },
        onDismissBarcode = { pendingDeleteBarcodeId = null },
    )
}

@Composable
private fun CompareDialogsHost(
    state: CompareUiState,
    pendingDeleteScanId: Long?,
    pendingDeleteBarcodeId: String?,
    onAction: (CompareAction) -> Unit,
    onDismissScan: () -> Unit,
    onDismissBarcode: () -> Unit,
) {
    val scanToDelete = state.savedScans.firstOrNull { it.id == pendingDeleteScanId }
    if (scanToDelete != null) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.compare_delete_scan_title),
            body = stringResource(R.string.compare_delete_scan_body, scanToDelete.productName),
            onConfirm = {
                onDismissScan()
                onAction(CompareAction.DeleteScan(scanToDelete.id))
            },
            onDismiss = onDismissScan,
        )
    }
    val barcodeToDelete = state.barcodeMemory.firstOrNull { it.barcode == pendingDeleteBarcodeId }
    if (barcodeToDelete != null) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.compare_delete_barcode_title),
            body =
            stringResource(
                R.string.compare_delete_barcode_body,
                barcodeToDelete.barcode,
                barcodeToDelete.productName,
            ),
            onConfirm = {
                onDismissBarcode()
                onAction(CompareAction.DeleteBarcode(barcodeToDelete.barcode))
            },
            onDismiss = onDismissBarcode,
        )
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
            stringResource(R.string.compare_title),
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
                    label = { Text(stringResource(tab.labelRes)) },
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
    onExploreProPlans: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (state.tier != AppTier.PRO) {
            ProPreviewCalloutCard(
                featureTitle = stringResource(R.string.compare_pro_shelf_title),
                featureDescription = stringResource(R.string.compare_pro_shelf_desc),
                isBillingLive = state.isBillingLive,
                onUnlockPreview = onExploreProPlans,
            )
            return
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { onAction(CompareAction.LoadDemoPair) }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.compare_btn_load_demo_pair))
            }
            OutlinedButton(
                onClick = { onAction(CompareAction.SwapShelves) },
                enabled = state.shelfLeft != null || state.shelfRight != null,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Icon(Icons.Outlined.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.compare_btn_swap))
            }
        }

        val comp = state.comparison
        if (comp == null) {
            EmptyVaultCard(
                icon = Icons.AutoMirrored.Outlined.CompareArrows,
                title = stringResource(R.string.compare_empty_shelf_title),
                subtitle = stringResource(R.string.compare_empty_shelf_subtitle),
            )
        } else {
            ComparisonResultCard(comp)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ComparisonResultCard(comp: ShelfComparisonResult) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(comparisonSummaryText(comp), style = MaterialTheme.typography.titleMedium)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SlotHeaderBox(
                    slot = stringResource(R.string.compare_slot_a),
                    name = comp.leftName,
                    avoidCount = comp.leftAvoidCount,
                    checkCount = comp.leftAmbiguousCount,
                    modifier = Modifier.weight(1f),
                )
                SlotHeaderBox(
                    slot = stringResource(R.string.compare_slot_b),
                    name = comp.rightName,
                    avoidCount = comp.rightAvoidCount,
                    checkCount = comp.rightAmbiguousCount,
                    modifier = Modifier.weight(1f),
                )
            }
            HorizontalDivider()
            TriggerListSection(stringResource(R.string.compare_shared_triggers), comp.sharedTriggers)
            TriggerListSection(stringResource(R.string.compare_only_in_format, comp.leftName), comp.uniqueLeftTriggers)
            TriggerListSection(
                stringResource(R.string.compare_only_in_format, comp.rightName),
                comp.uniqueRightTriggers,
            )
            if (comp.macroDeltas.isNotEmpty()) {
                HorizontalDivider()
                Text(stringResource(R.string.compare_macro_deltas_title), style = MaterialTheme.typography.titleSmall)
                for (delta in comp.macroDeltas) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val deltaDisplay =
                            delta.deltaNumericDisplay?.let { stringResource(R.string.compare_macro_b_vs_a, it) }
                                ?: stringResource(R.string.compare_macro_na)
                        Text(localizedMacroLabel(delta.label), style = MaterialTheme.typography.bodySmall)
                        Text(
                            text =
                            stringResource(
                                R.string.compare_macro_delta_format,
                                delta.leftDisplay,
                                delta.rightDisplay,
                                deltaDisplay,
                            ),
                            style = MonoCodeStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun comparisonSummaryText(comp: ShelfComparisonResult): String = when (comp.summaryKind) {
    ComparisonSummaryKind.LEFT_FEWER_AVOID ->
        stringResource(
            R.string.compare_summary_fewer_avoid,
            comp.leftName,
            comp.leftAvoidCount,
            comp.rightAvoidCount,
        )
    ComparisonSummaryKind.RIGHT_FEWER_AVOID ->
        stringResource(
            R.string.compare_summary_fewer_avoid,
            comp.rightName,
            comp.rightAvoidCount,
            comp.leftAvoidCount,
        )
    ComparisonSummaryKind.LEFT_FEWER_AMBIGUOUS ->
        stringResource(
            R.string.compare_summary_fewer_ambiguous,
            comp.leftAvoidCount,
            comp.leftName,
        )
    ComparisonSummaryKind.RIGHT_FEWER_AMBIGUOUS ->
        stringResource(
            R.string.compare_summary_fewer_ambiguous,
            comp.rightAvoidCount,
            comp.rightName,
        )
    ComparisonSummaryKind.TIE ->
        stringResource(
            R.string.compare_summary_tie,
            comp.leftAvoidCount,
            comp.leftAmbiguousCount,
        )
}

@Composable
private fun SlotHeaderBox(
    slot: String,
    name: String,
    avoidCount: Int,
    checkCount: Int,
    modifier: Modifier = Modifier,
) {
    val slotCd = stringResource(R.string.compare_slot_cd, slot, name, avoidCount, checkCount)
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.small,
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = slotCd },
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                stringResource(R.string.compare_slot_label, slot),
                style = MonoCodeStyle,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
                text = name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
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
            text = if (items.isEmpty()) stringResource(R.string.compare_none) else items.joinToString(", "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PantryAuditExportBar(
    state: CompareUiState,
    onExploreProPlans: () -> Unit,
    onExportMarkdown: () -> Unit,
    onExportCsv: () -> Unit,
    onExportPdf: () -> Unit,
) {
    if (state.tier != AppTier.PRO) {
        ProPreviewCalloutCard(
            featureTitle = stringResource(R.string.compare_pro_audit_title),
            featureDescription = stringResource(R.string.compare_pro_audit_desc),
            isBillingLive = state.isBillingLive,
            onUnlockPreview = onExploreProPlans,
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
                stringResource(
                    R.string.compare_audit_summary_format,
                    state.pantryAuditItems.size,
                    state.savedScans.size,
                ),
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
                    Text(stringResource(R.string.compare_export_markdown))
                }
                OutlinedButton(
                    onClick = onExportCsv,
                    enabled = state.savedScans.isNotEmpty(),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Outlined.TableView, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.compare_export_csv))
                }
                Button(
                    onClick = onExportPdf,
                    enabled = state.savedScans.isNotEmpty(),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.compare_export_pdf))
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
    onRequestDelete: () -> Unit,
) {
    val verdictCd =
        stringResource(
            R.string.compare_scan_verdict_cd,
            stringResource(record.overallVerdict.labelRes),
            record.avoidCount,
            record.ambiguousCount,
        )
    val auditCd = stringResource(R.string.compare_chip_audit_cd, record.productName)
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
                    modifier = Modifier.semantics { contentDescription = verdictCd },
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
                    ) { Text(stringResource(R.string.compare_btn_load_a)) }
                    TextButton(
                        onClick = { onAction(CompareAction.AssignScanToShelf(record, isSlotA = false)) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text(stringResource(R.string.compare_btn_load_b)) }
                    FilterChip(
                        selected = record.isInPantryAudit,
                        onClick = { onAction(CompareAction.TogglePantryAudit(record.id, !record.isInPantryAudit)) },
                        label = { Text(stringResource(R.string.compare_chip_audit)) },
                        modifier =
                        Modifier
                            .heightIn(min = 48.dp)
                            .semantics { contentDescription = auditCd },
                    )
                }
                IconButton(
                    onClick = onRequestDelete,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.compare_cd_delete_scan, record.productName),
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
                    stringResource(
                        R.string.compare_barcode_meta_format,
                        record.barcode,
                        record.lastVerdict.glyph,
                        stringResource(record.lastVerdict.labelRes),
                    ),
                    style = MonoCodeStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = stringResource(R.string.compare_cd_delete_barcode, record.productName),
                )
            }
        }
    }
}

@Composable
private fun EmptyVaultCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ConfirmDeleteDialog(
    title: String,
    body: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(body, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors =
                ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.action_delete))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
