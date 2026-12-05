package io.appfactory.labelray.ui.screens.scan

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.labelray.R
import io.appfactory.labelray.domain.model.DemoLabelBenchSamples
import io.appfactory.labelray.ui.components.ArHighlightOverlay
import io.appfactory.labelray.ui.components.IngredientDetailSheet
import io.appfactory.labelray.ui.components.LabelCameraPreview
import io.appfactory.labelray.ui.components.StructuredLabelSheet
import kotlinx.coroutines.delay

@Composable
fun ScanScreen(
    viewModel: ScanViewModel,
    widthSizeClass: WindowWidthSizeClass,
    onNavigateToProfiles: () -> Unit,
    onExploreProPlans: () -> Unit = { viewModel.dispatch(ScanAction.UnlockProPreview) },
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var hasCameraPermission by rememberSaveable {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var showPasteDialog by rememberSaveable { mutableStateOf(false) }
    var showSaveDialog by rememberSaveable { mutableStateOf(false) }
    var showBarcodeDialog by rememberSaveable { mutableStateOf(false) }

    CameraPermissionResumeSyncEffect(context) { hasCameraPermission = it }

    val cameraPermissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            hasCameraPermission = granted
            if (granted) {
                viewModel.dispatch(ScanAction.SetUseDemoBench(false))
            }
        }
    val photoPickerLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) viewModel.analyzeImageUri(context, uri)
        }

    val showLiveCamera = hasCameraPermission && !state.isCameraUnavailable && !state.useDemoBench
    LaunchedEffect(showLiveCamera) {
        if (showLiveCamera) {
            viewModel.dispatch(ScanAction.PrepareLiveCamera)
        }
    }
    LaunchedEffect(state.avoidLockEventCount) {
        if (state.avoidLockEventCount > 0L && state.allergenHapticsEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }
    LaunchedEffect(state.statusBanner) {
        if (state.statusBanner != null) {
            delay(2_800)
            viewModel.dispatch(ScanAction.ClearStatusBanner)
        }
    }
    val layoutCallbacks =
        ScanLayoutCallbacks(
            onRequestPermission = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
            onPickPhoto = {
                photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onOpenPaste = { showPasteDialog = true },
            onOpenSave = { showSaveDialog = true },
            onOpenBarcode = { showBarcodeDialog = true },
            onNavigateToProfiles = onNavigateToProfiles,
        )

    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        if (widthSizeClass != WindowWidthSizeClass.Compact) {
            ExpandedScanLayout(state, showLiveCamera, hasCameraPermission, viewModel, layoutCallbacks)
        } else {
            CompactScanLayout(state, showLiveCamera, hasCameraPermission, viewModel, layoutCallbacks)
        }
        ScanStatusBannerOverlay(state.statusBanner, Modifier.align(Alignment.TopCenter))
    }

    ScanDialogsAndSheets(
        state = state,
        showPasteDialog = showPasteDialog,
        showSaveDialog = showSaveDialog,
        showBarcodeDialog = showBarcodeDialog,
        onDismissPaste = { showPasteDialog = false },
        onDismissSave = { showSaveDialog = false },
        onDismissBarcode = { showBarcodeDialog = false },
        onExploreProPlans = onExploreProPlans,
        viewModel = viewModel,
    )
}

@Composable
private fun CameraPermissionResumeSyncEffect(
    context: android.content.Context,
    onPermissionState: (Boolean) -> Unit,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    onPermissionState(
                        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                            PackageManager.PERMISSION_GRANTED,
                    )
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
}

@Composable
private fun CompactScanLayout(
    state: ScanUiState,
    showLiveCamera: Boolean,
    hasCameraPermission: Boolean,
    viewModel: ScanViewModel,
    callbacks: ScanLayoutCallbacks,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
        val fontScale = LocalDensity.current.fontScale
        val useScrollFallback = maxHeight < 580.dp || (fontScale >= 1.3f && maxHeight < 760.dp)
        val scrollModifier = if (useScrollFallback) Modifier.verticalScroll(rememberScrollState()) else Modifier
        Column(
            modifier = Modifier.fillMaxSize().then(scrollModifier).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ScanHudTopBar(
                state = state,
                hasCameraPermission = hasCameraPermission,
                onAction = viewModel::dispatch,
                onNavigateToProfiles = callbacks.onNavigateToProfiles,
            )
            val viewportModifier =
                when {
                    useScrollFallback && showLiveCamera -> Modifier.fillMaxWidth().height(260.dp)
                    useScrollFallback -> Modifier.fillMaxWidth()
                    else -> Modifier.weight(1f).fillMaxWidth()
                }
            Box(modifier = viewportModifier) {
                ScanViewportContent(
                    state = state,
                    showLiveCamera = showLiveCamera,
                    hasCameraPermission = hasCameraPermission,
                    viewModel = viewModel,
                    callbacks = callbacks,
                    enableBenchScroll = !useScrollFallback,
                )
            }
            ScanVerdictBottomTray(
                state = state,
                onAction = viewModel::dispatch,
                onOpenSaveDialog = callbacks.onOpenSave,
                onOpenBarcodeDialog = callbacks.onOpenBarcode,
            )
        }
    }
}

@Composable
private fun ExpandedScanLayout(
    state: ScanUiState,
    showLiveCamera: Boolean,
    hasCameraPermission: Boolean,
    viewModel: ScanViewModel,
    callbacks: ScanLayoutCallbacks,
) {
    Row(
        modifier = Modifier.fillMaxSize().statusBarsPadding().imePadding().padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(modifier = Modifier.weight(1.2f).fillMaxHeight()) {
            ScanViewportContent(state, showLiveCamera, hasCameraPermission, viewModel, callbacks)
        }
        Column(
            modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ScanHudTopBar(
                state = state,
                hasCameraPermission = hasCameraPermission,
                onAction = viewModel::dispatch,
                onNavigateToProfiles = callbacks.onNavigateToProfiles,
            )
            ScanVerdictBottomTray(
                state = state,
                onAction = viewModel::dispatch,
                onOpenSaveDialog = callbacks.onOpenSave,
                onOpenBarcodeDialog = callbacks.onOpenBarcode,
            )
        }
    }
}

@Composable
private fun ScanStatusBannerOverlay(
    statusBanner: String?,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = statusBanner != null,
        modifier = modifier.statusBarsPadding().padding(top = 6.dp),
    ) {
        statusBanner?.let { banner ->
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                shape = MaterialTheme.shapes.small,
                tonalElevation = 6.dp,
            ) {
                Text(
                    text = banner,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun ScanViewportContent(
    state: ScanUiState,
    showLiveCamera: Boolean,
    hasCameraPermission: Boolean,
    viewModel: ScanViewModel,
    callbacks: ScanLayoutCallbacks,
    enableBenchScroll: Boolean = true,
) {
    if (showLiveCamera) {
        val haptic = LocalHapticFeedback.current
        Box(modifier = Modifier.fillMaxSize()) {
            LabelCameraPreview(
                torchEnabled = state.torchEnabled,
                isFrozen = state.isFrozen,
                onFrameBitmap = viewModel::analyzeCameraBitmap,
                onCameraUnavailable = { viewModel.dispatch(ScanAction.MarkCameraUnavailable) },
                onFrozenFrameCaptured = { frame -> viewModel.dispatch(ScanAction.CaptureFrozenFrame(frame)) },
                modifier = Modifier.fillMaxSize(),
            )
            val frozenFrame = state.frozenFrame
            if (state.isFrozen && frozenFrame != null) {
                Image(
                    bitmap = frozenFrame,
                    contentDescription = stringResource(R.string.scan_cd_frozen_frame),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            ArHighlightOverlay(
                highlights = state.analysis?.highlights.orEmpty(),
                isScanningActive = !state.isFrozen,
                selectedHighlightId = state.selectedHighlight?.id,
                onSelectHighlight = { highlight ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.dispatch(ScanAction.SelectHighlight(highlight))
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
    } else {
        InteractiveDemoBenchStage(
            state = state,
            hasCameraPermission = hasCameraPermission,
            onRequestCameraPermission = callbacks.onRequestPermission,
            onPickPhoto = callbacks.onPickPhoto,
            onOpenPasteDialog = callbacks.onOpenPaste,
            onAction = viewModel::dispatch,
            enableScroll = enableBenchScroll,
        )
    }
}

@Composable
private fun ScanDialogsAndSheets(
    state: ScanUiState,
    showPasteDialog: Boolean,
    showSaveDialog: Boolean,
    showBarcodeDialog: Boolean,
    onDismissPaste: () -> Unit,
    onDismissSave: () -> Unit,
    onDismissBarcode: () -> Unit,
    onExploreProPlans: () -> Unit,
    viewModel: ScanViewModel,
) {
    state.selectedHighlight?.let { highlight ->
        IngredientDetailSheet(
            highlight = highlight,
            tier = state.tier,
            isBillingLive = state.isBillingLive,
            onUnlockProPreview = {
                viewModel.dispatch(ScanAction.SelectHighlight(null))
                onExploreProPlans()
            },
            onDismiss = { viewModel.dispatch(ScanAction.SelectHighlight(null)) },
        )
    }
    if (state.showStructuredSheet) {
        state.analysis?.let { current ->
            StructuredLabelSheet(
                analysis = current,
                tier = state.tier,
                isBillingLive = state.isBillingLive,
                onUnlockProPreview = {
                    viewModel.dispatch(ScanAction.SetShowStructuredSheet(false))
                    onExploreProPlans()
                },
                onSelectHighlight = {
                    viewModel.dispatch(ScanAction.SetShowStructuredSheet(false))
                    viewModel.dispatch(ScanAction.SelectHighlight(it))
                },
                onDismiss = { viewModel.dispatch(ScanAction.SetShowStructuredSheet(false)) },
            )
        }
    }
    if (showPasteDialog) {
        PasteLabelDialog(
            onDismiss = onDismissPaste,
            onAnalyze = { raw ->
                onDismissPaste()
                viewModel.dispatch(ScanAction.AnalyzeCustomText(raw))
            },
        )
    }
    if (showSaveDialog) {
        val localizedSampleTitle =
            DemoLabelBenchSamples.samples
                .firstOrNull { it.id == state.activeSampleId }
                ?.let { stringResource(it.titleRes) }
        val defaultTitle =
            localizedSampleTitle
                ?: state.analysis?.knownBarcodeProductName
                ?: state.analysis?.structuredFields?.productTitleGuess
                ?: stringResource(R.string.scan_default_grocery_label)
        SaveScanDialog(
            defaultName = defaultTitle,
            onDismiss = onDismissSave,
            onSave = { name, audit ->
                onDismissSave()
                viewModel.dispatch(ScanAction.SaveScan(name, audit))
            },
        )
    }
    if (showBarcodeDialog) {
        SaveBarcodeDialog(
            initialBarcode = state.analysis?.detectedBarcode.orEmpty(),
            initialName = state.analysis?.knownBarcodeProductName.orEmpty(),
            onDismiss = onDismissBarcode,
            onConfirm = { code, name, brand ->
                onDismissBarcode()
                viewModel.dispatch(ScanAction.SaveBarcode(code, name, brand))
            },
        )
    }
}

private data class ScanLayoutCallbacks(
    val onRequestPermission: () -> Unit,
    val onPickPhoto: () -> Unit,
    val onOpenPaste: () -> Unit,
    val onOpenSave: () -> Unit,
    val onOpenBarcode: () -> Unit,
    val onNavigateToProfiles: () -> Unit,
)
