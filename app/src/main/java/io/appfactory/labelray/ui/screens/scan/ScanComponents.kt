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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.labelray.R
import io.appfactory.labelray.domain.model.DemoLabelBenchSamples
import io.appfactory.labelray.domain.model.DemoLabelSample
import io.appfactory.labelray.domain.model.IngredientSeverity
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
                        label = { Text(stringResource(R.string.scan_mode_food)) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                    FilterChip(
                        selected = state.scanMode == ScanMode.COSMETIC_INCI,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAction(ScanAction.SetMode(ScanMode.COSMETIC_INCI))
                        },
                        label = { Text(stringResource(R.string.scan_mode_cosmetic)) },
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
                        contentDescription =
                        stringResource(
                            if (state.torchEnabled) R.string.scan_cd_torch_off else R.string.scan_cd_torch_on,
                        ),
                    )
                }
                IconButton(onClick = { onAction(ScanAction.ToggleFrozen) }, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = if (state.isFrozen) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                        contentDescription =
                        stringResource(
                            if (state.isFrozen) R.string.scan_cd_resume_live else R.string.scan_cd_freeze_frame,
                        ),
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
                    stringResource(
                        if (state.useDemoBench) R.string.scan_cd_switch_camera else R.string.scan_cd_open_bench,
                    ),
                )
            }
        }
    }
}

/** Resolves the seeded default profile name to a localized label when displayed. */
@Composable
internal fun localizedProfileName(rawName: String?): String =
    if (rawName.isNullOrBlank() || rawName == "My Profile") {
        stringResource(R.string.scan_my_profile)
    } else {
        rawName
    }

@Composable
private fun ScanProfileStrip(
    state: ScanUiState,
    onNavigateToProfiles: () -> Unit,
) {
    val activeLabels =
        if (state.familySweepActive) {
            stringResource(R.string.scan_family_sweep_members, state.effectiveProfiles.size)
        } else {
            val profile = state.effectiveProfiles.firstOrNull()
            val presetLabels = profile?.presets?.take(3)?.map { stringResource(it.shortLabelRes) }.orEmpty()
            val presetText =
                presetLabels
                    .joinToString(" · ")
                    .ifEmpty { stringResource(R.string.scan_no_presets) }
            val profileName = localizedProfileName(profile?.name)
            stringResource(R.string.scan_profile_strip_format, profileName, presetText)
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
                text = stringResource(R.string.action_switch),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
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
    enableScroll: Boolean = true,
) {
    val containerModifier =
        if (enableScroll) {
            modifier.fillMaxSize().verticalScroll(rememberScrollState())
        } else {
            modifier.fillMaxWidth()
        }
    Column(
        modifier = containerModifier.padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BenchActionButtonsRow(hasCameraPermission, onRequestCameraPermission, onPickPhoto, onOpenPasteDialog)
        SimulatedPackagingCard(
            analysis = state.analysis,
            activeSampleId = state.activeSampleId,
            previewImage = state.previewImage,
            isAnalyzing = state.isAnalyzingPhoto,
            selectedHighlightId = state.selectedHighlight?.id,
            onSelectHighlight = { onAction(ScanAction.SelectHighlight(it)) },
        )
        Text(
            text = stringResource(R.string.scan_sample_labels_heading),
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
                Text(stringResource(R.string.scan_btn_enable_camera))
            }
        }
        OutlinedButton(onClick = onPickPhoto, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.scan_btn_scan_photo))
        }
        OutlinedButton(onClick = onOpenPasteDialog, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.scan_btn_paste_label))
        }
    }
}

@Composable
private fun SimulatedPackagingCard(
    analysis: LabelScanAnalysis?,
    activeSampleId: String?,
    previewImage: ImageBitmap?,
    isAnalyzing: Boolean,
    selectedHighlightId: String?,
    onSelectHighlight: (MatchedIngredientHighlight) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val localizedSampleTitle =
        DemoLabelBenchSamples.samples
            .firstOrNull { it.id == activeSampleId }
            ?.let { stringResource(it.titleRes) }
    val resolvedCardTitle =
        localizedSampleTitle
            ?: analysis?.knownBarcodeProductName
            ?: analysis?.structuredFields?.productTitleGuess
            ?: stringResource(R.string.scan_bench_default_title)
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
                        contentDescription = stringResource(R.string.scan_cd_photo_preview),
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
                        text = resolvedCardTitle,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = analysis?.rawText?.take(360) ?: stringResource(R.string.scan_bench_empty_hint),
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
                text = stringResource(R.string.scan_bench_tap_hint),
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
            Text(stringResource(sample.titleRes), style = MaterialTheme.typography.titleSmall)
            Text(
                text = stringResource(sample.subtitleRes),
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
                        stringResource(R.string.scan_tray_empty_prompt),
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
                    val localizedSampleTitle =
                        DemoLabelBenchSamples.samples
                            .firstOrNull { it.id == state.activeSampleId }
                            ?.let { stringResource(it.titleRes) }
                    BarcodeStatusRow(
                        barcode = analysis.detectedBarcode,
                        knownName = localizedSampleTitle ?: analysis.knownBarcodeProductName,
                        onSaveBarcode = onOpenBarcodeDialog,
                    )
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
                text = stringResource(R.string.disclaimer_tray),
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
                stringResource(
                    when {
                        match.isCrossContactWarning -> R.string.scan_chip_status_may_contain
                        match.severity == IngredientSeverity.AVOID -> R.string.scan_chip_status_avoid
                        match.severity == IngredientSeverity.AMBIGUOUS -> R.string.scan_chip_status_ambiguous
                        else -> R.string.scan_chip_status_safe
                    },
                )
            val chipCd = stringResource(R.string.scan_chip_inspect_cd, match.canonicalName, statusText)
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
                        contentDescription = chipCd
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
                text =
                if (!knownName.isNullOrBlank()) {
                    stringResource(R.string.scan_barcode_known_format, barcode, knownName)
                } else {
                    stringResource(R.string.scan_barcode_format, barcode)
                },
                style = MonoCodeStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        TextButton(onClick = onSaveBarcode, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.scan_btn_save_barcode), maxLines = 1, overflow = TextOverflow.Ellipsis)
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
            Text(stringResource(R.string.scan_btn_inspect_card))
        }
        OutlinedButton(onClick = onOpenSaveDialog, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.Outlined.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.action_save))
        }
        OutlinedButton(onClick = onAssignShelfA, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.AutoMirrored.Outlined.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.scan_btn_pin_a))
        }
        OutlinedButton(onClick = onAssignShelfB, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(Icons.AutoMirrored.Outlined.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.scan_btn_pin_b))
        }
    }
}

@Composable
fun PasteLabelDialog(
    onDismiss: () -> Unit,
    onAnalyze: (String) -> Unit,
) {
    val defaultSample = stringResource(R.string.scan_paste_default_sample)
    var text by rememberSaveable { mutableStateOf(defaultSample) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.scan_paste_dialog_title)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text(stringResource(R.string.scan_paste_field_label)) },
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
                Text(stringResource(R.string.scan_paste_btn_analyze))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_cancel))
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
        title = { Text(stringResource(R.string.scan_save_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.scan_field_product_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                FilterChip(
                    selected = includeInAudit,
                    onClick = { includeInAudit = !includeInAudit },
                    label = { Text(stringResource(R.string.scan_save_include_audit)) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name, includeInAudit) }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_cancel))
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
        title = { Text(stringResource(R.string.scan_barcode_dialog_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = barcode,
                    onValueChange = { barcode = it },
                    label = { Text(stringResource(R.string.scan_field_barcode_code)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = productName,
                    onValueChange = { productName = it },
                    label = { Text(stringResource(R.string.scan_field_product_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = brand,
                    onValueChange = { brand = it },
                    label = { Text(stringResource(R.string.scan_field_brand_optional)) },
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
                Text(stringResource(R.string.scan_btn_save_offline))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
