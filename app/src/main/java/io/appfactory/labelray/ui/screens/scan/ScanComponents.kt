package io.appfactory.labelray.ui.screens.scan

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.FlashlightOff
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.labelray.domain.model.DemoLabelBenchSamples
import io.appfactory.labelray.domain.model.DemoLabelSample
import io.appfactory.labelray.domain.model.LabelScanAnalysis
import io.appfactory.labelray.domain.model.MatchedIngredientHighlight
import io.appfactory.labelray.domain.model.ScanMode
import io.appfactory.labelray.ui.components.ArHighlightOverlay
import io.appfactory.labelray.ui.components.SeverityBadge
import io.appfactory.labelray.ui.components.VerdictSummaryBanner
import io.appfactory.labelray.ui.theme.LabelRayTheme
import io.appfactory.labelray.ui.theme.MonoCodeStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScanHudTopBar(
    state: ScanUiState,
    hasCameraPermission: Boolean,
    onAction: (ScanAction) -> Unit,
    onNavigateToProfiles: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = LabelRayTheme.semantic.hudOverlayBackground,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        tonalElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    FilterChip(
                        selected = state.scanMode == ScanMode.FOOD,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAction(ScanAction.SetMode(ScanMode.FOOD))
                        },
                        label = { Text("Food") },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                    FilterChip(
                        selected = state.scanMode == ScanMode.COSMETIC_INCI,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAction(ScanAction.SetMode(ScanMode.COSMETIC_INCI))
                        },
                        label = { Text("Cosmetic INCI") },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
                CameraToolbarIcons(state, hasCameraPermission, onAction)
            }
            ScanProfileStrip(state = state, onNavigateToProfiles = onNavigateToProfiles)
        }
    }
}

@Composable
private fun CameraToolbarIcons(
    state: ScanUiState,
    hasCameraPermission: Boolean,
    onAction: (ScanAction) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    if (hasCameraPermission && !state.isCameraUnavailable) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!state.useDemoBench) {
                IconButton(onClick = { onAction(ScanAction.ToggleTorch) }, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector =
                        if (state.torchEnabled) Icons.Outlined.FlashlightOn else Icons.Outlined.FlashlightOff,
                        contentDescription = if (state.torchEnabled) "Turn off torch" else "Turn on torch",
                    )
                }
                IconButton(onClick = { onAction(ScanAction.ToggleFrozen) }, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = if (state.isFrozen) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                        contentDescription = if (state.isFrozen) "Resume live scan" else "Freeze frame",
                    )
                }
            }
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onAction(ScanAction.SetUseDemoBench(!state.useDemoBench))
                },
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = if (state.useDemoBench) Icons.Outlined.CameraAlt else Icons.Outlined.Science,
                    contentDescription =
                    if (state.useDemoBench) "Switch to live camera" else "Open demo and photo bench",
                )
            }
        }
    }
}

@Composable
private fun ScanProfileStrip(
    state: ScanUiState,
    onNavigateToProfiles: () -> Unit,
) {
    val activeLabels =
        if (state.familySweepActive) {
            "Family Sweep (${state.effectiveProfiles.size} members)"
        } else {
            val profile = state.effectiveProfiles.firstOrNull()
            val presetText =
                profile?.presets
                    ?.take(3)
                    ?.joinToString(" · ") { it.shortLabel }
                    ?.ifEmpty { "No presets" }
                    ?: "My Profile"
            "${profile?.name ?: "My Profile"}: $presetText"
        }

    Surface(
        onClick = onNavigateToProfiles,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = activeLabels,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "Switch",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
fun InteractiveDemoBenchStage(
    state: ScanUiState,
    hasCameraPermission: Boolean,
    onRequestCameraPermission: () -> Unit,
    onPickPhoto: () -> Unit,
    onOpenPasteDialog: () -> Unit,
    onAction: (ScanAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BenchActionButtonsRow(hasCameraPermission, onRequestCameraPermission, onPickPhoto, onOpenPasteDialog)
        SimulatedPackagingCard(
            analysis = state.analysis,
            previewImage = state.previewImage,
            isAnalyzing = state.isAnalyzingPhoto,
            selectedHighlightId = state.selectedHighlight?.id,
            onSelectHighlight = { onAction(ScanAction.SelectHighlight(it)) },
        )
        Text(
            text = "Instant Sample Labels (100% Offline)",
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.semantics { heading() },
        )
        for (sample in DemoLabelBenchSamples.samples) {
            DemoSampleCard(
                sample = sample,
                selected = state.activeSampleId == sample.id,
                onClick = { onAction(ScanAction.LoadSample(sample)) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BenchActionButtonsRow(
    hasCameraPermission: Boolean,
    onRequestCameraPermission: () -> Unit,
    onPickPhoto: () -> Unit,
    onOpenPasteDialog: () -> Unit,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (!hasCameraPermission) {
            Button(onClick = onRequestCameraPermission, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Enable Live Camera")
            }
        }
        OutlinedButton(onClick = onPickPhoto, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Scan Photo")
        }
        OutlinedButton(onClick = onOpenPasteDialog, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Paste Label")
        }
    }
}

@Composable
private fun SimulatedPackagingCard(
    analysis: LabelScanAnalysis?,
    previewImage: ImageBitmap?,
    isAnalyzing: Boolean,
    selectedHighlightId: String?,
    onSelectHighlight: (MatchedIngredientHighlight) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().heightIn(min = 216.dp)) {
                if (previewImage != null) {
                    Image(
                        bitmap = previewImage,
                        contentDescription = "Scanned ingredient label photo preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize(),
                    )
                    Box(
                        modifier =
                        Modifier
                            .matchParentSize()
                            .background(LabelRayTheme.semantic.hudOverlayBackground.copy(alpha = 0.90f)),
                    )
                }
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 216.dp).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text =
                        analysis?.knownBarcodeProductName
                            ?: analysis?.structuredFields?.productTitleGuess
                            ?: "Interactive Label Bench",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = analysis?.rawText?.take(360) ?: "Tap any sample product below to test live AR boxes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 7,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (analysis != null) {
                    ArHighlightOverlay(
                        highlights = analysis.highlights,
                        isScanningActive = isAnalyzing,
                        selectedHighlightId = selectedHighlightId,
                        cornerBracketColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f),
                        onSelectHighlight = { match ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectHighlight(match)
                        },
                        modifier = Modifier.matchParentSize(),
                    )
                }
            }
            Text(
                text = "Tap any colored AR badge or match chip below to inspect",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun DemoSampleCard(
    sample: DemoLabelSample,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        color =
        if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        border =
        BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        ),
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(sample.title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = sample.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun ScanVerdictBottomTray(
    state: ScanUiState,
    onAction: (ScanAction) -> Unit,
    onOpenSaveDialog: () -> Unit,
    onOpenBarcodeDialog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val analysis = state.analysis
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = LabelRayTheme.semantic.hudOverlayBackground,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        tonalElevation = 4.dp,
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (analysis == null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CameraAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        "Point camera at an ingredient list or pick a sample label.",
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
            } else {
                VerdictSummaryBanner(
                    verdict = analysis.overallVerdict,
                    avoidCount = analysis.avoidCount,
                    ambiguousCount = analysis.ambiguousCount,
                    safeCount = analysis.safeCount,
                )
                if (!analysis.detectedBarcode.isNullOrBlank()) {
                    BarcodeStatusRow(analysis.detectedBarcode, analysis.knownBarcodeProductName, onOpenBarcodeDialog)
                }
                if (analysis.highlights.isNotEmpty()) {
                    MatchedIngredientChipsRow(analysis.highlights) { onAction(ScanAction.SelectHighlight(it)) }
                }
                ScanTrayActionsRow(
                    onOpenStructuredSheet = { onAction(ScanAction.SetShowStructuredSheet(true)) },
                    onOpenSaveDialog = onOpenSaveDialog,
                    onAssignShelfA = { onAction(ScanAction.PinShelfA) },
                    onAssignShelfB = { onAction(ScanAction.PinShelfB) },
                )
            }
            Text(
                text = "Informational aid only — not medical advice. Always verify physical packaging.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MatchedIngredientChipsRow(
    highlights: List<MatchedIngredientHighlight>,
    onSelectHighlight: (MatchedIngredientHighlight) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        for (match in highlights.take(8)) {
            val statusText =
                if (match.isCrossContactWarning) "may contain" else match.severity.name.lowercase()
            Surface(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectHighlight(match)
                },
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier =
                Modifier
                    .heightIn(min = 48.dp)
                    .semantics(mergeDescendants = true) {
                        contentDescription = "Inspect ${match.canonicalName}, status $statusText"
                    },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SeverityBadge(
                        severity = match.severity,
                        isCrossContact = match.isCrossContactWarning,
                        clearSemantics = true,
                    )
                    Text(
                        text = match.code ?: match.canonicalName,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BarcodeStatusRow(
    barcode: String,
    knownName: String?,
    onSaveBarcode: () -> Unit,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(vertical = 8.dp),
        ) {
            Icon(Icons.Outlined.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
            Text(
                text = if (!knownName.isNullOrBlank()) "$barcode • $knownName" else "Barcode: $barcode",
                style = MonoCodeStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        TextButton(onClick = onSaveBarcode, modifier = Modifier.heightIn(min = 48.dp)) {
            Text("Save Barcode", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScanTrayActionsRow(
    onOpenStructuredSheet: () -> Unit,
    onOpenSaveDialog: () -> Unit,
    onAssignShelfA: () -> Unit,
    onAssignShelfB: () -> Unit,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(onClick = onOpenStructuredSheet, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Inspect Card")
        }
        OutlinedButton(onClick = onOpenSaveDialog, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Save")
        }
        OutlinedButton(onClick = onAssignShelfA, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.AutoMirrored.Outlined.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Pin A")
        }
        OutlinedButton(onClick = onAssignShelfB, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.AutoMirrored.Outlined.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Pin B")
        }
    }
}

@Composable
fun PasteLabelDialog(
    onDismiss: () -> Unit,
    onAnalyze: (String) -> Unit,
) {
    var text by rememberSaveable {
        mutableStateOf(
            "Ingredients: Enriched wheat flour, sugar, palm oil, whey powder, " +
                "soy lecithin, E471, E120.\nMay contain: peanuts.",
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Paste or Type Label Text") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Ingredient paragraph & macros") },
                minLines = 4,
                maxLines = 8,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(
                onClick = { onAnalyze(text) },
                enabled = text.isNotBlank(),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text("Analyze Offline")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel")
            }
        },
    )
}

@Composable
fun SaveScanDialog(
    defaultName: String,
    onDismiss: () -> Unit,
    onSave: (String, Boolean) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(defaultName) }
    var includeInAudit by rememberSaveable { mutableStateOf(true) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save Label & Barcode Memory") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Product Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                FilterChip(
                    selected = includeInAudit,
                    onClick = { includeInAudit = !includeInAudit },
                    label = { Text("Include in Batch Pantry Audit") },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name, includeInAudit) }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel")
            }
        },
    )
}

@Composable
fun SaveBarcodeDialog(
    initialBarcode: String,
    initialName: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String) -> Unit,
) {
    var barcode by rememberSaveable { mutableStateOf(initialBarcode) }
    var productName by rememberSaveable { mutableStateOf(initialName) }
    var brand by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Remember Local Barcode") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = barcode,
                    onValueChange = { barcode = it },
                    label = { Text("Barcode (EAN / UPC)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = productName,
                    onValueChange = { productName = it },
                    label = { Text("Product Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = brand,
                    onValueChange = { brand = it },
                    label = { Text("Brand (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(barcode, productName, brand) },
                enabled = barcode.isNotBlank() && productName.isNotBlank(),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text("Save Offline")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel")
            }
        },
    )
}
