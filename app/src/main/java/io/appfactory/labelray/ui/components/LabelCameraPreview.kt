package io.appfactory.labelray.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.view.ViewGroup
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.appfactory.labelray.platform.ImageBitmapUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ExecutionException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

private data class CameraFrameDispatchConfig(
    val scope: CoroutineScope,
    val isDisposed: AtomicBoolean,
    val isFrozenProvider: () -> Boolean,
    val onFrameBitmap: suspend (Bitmap) -> Unit,
    val isProcessing: AtomicBoolean,
    val lastProcessedMs: AtomicLong,
)

/**
 * Jetpack CameraX Preview + throttled ImageAnalysis stream for live OCR & barcode scanning.
 * Calls [onCameraUnavailable] gracefully if the device/emulator lacks camera hardware.
 */
@Composable
fun LabelCameraPreview(
    torchEnabled: Boolean,
    isFrozen: Boolean,
    onFrameBitmap: suspend (Bitmap) -> Unit,
    onCameraUnavailable: () -> Unit,
    modifier: Modifier = Modifier,
    onFrozenFrameCaptured: (ImageBitmap?) -> Unit = {},
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestFrozen by rememberUpdatedState(isFrozen)
    val latestOnFrame by rememberUpdatedState(onFrameBitmap)
    val latestOnUnavailable by rememberUpdatedState(onCameraUnavailable)
    val latestOnFrozenFrame by rememberUpdatedState(onFrozenFrameCaptured)

    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    val isProcessing = remember { AtomicBoolean(false) }
    val lastProcessedMs = remember { AtomicLong(0L) }

    val previewView =
        remember {
            PreviewView(context).apply {
                layoutParams =
                    ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }
        }

    LaunchedEffect(boundCamera, torchEnabled) {
        runCatching { boundCamera?.cameraControl?.enableTorch(torchEnabled) }
    }

    LaunchedEffect(isFrozen) {
        if (isFrozen) {
            val captured = runCatching { previewView.bitmap?.asImageBitmap() }.getOrNull()
            latestOnFrozenFrame(captured)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val isDisposed = AtomicBoolean(false)
        val analysisScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val analysisExecutor =
            Executors.newSingleThreadExecutor { runnable ->
                Thread(runnable, "labelray-camera-analysis").apply { isDaemon = true }
            }
        val dispatchConfig =
            CameraFrameDispatchConfig(
                scope = analysisScope,
                isDisposed = isDisposed,
                isFrozenProvider = { latestFrozen },
                onFrameBitmap = latestOnFrame,
                isProcessing = isProcessing,
                lastProcessedMs = lastProcessedMs,
            )
        var providerRef: ProcessCameraProvider? = null
        bindCameraLifecycle(
            context = context,
            lifecycleOwner = lifecycleOwner,
            previewView = previewView,
            executor = analysisExecutor,
            dispatchConfig = dispatchConfig,
            onProviderReady = { providerRef = it },
            onCameraBound = { boundCamera = it },
            onCameraUnavailable = {
                if (!isDisposed.get()) latestOnUnavailable()
            },
        )
        onDispose {
            isDisposed.set(true)
            analysisScope.cancel()
            runCatching { providerRef?.unbindAll() }
            boundCamera = null
            analysisExecutor.shutdownNow()
        }
    }

    AndroidView(factory = { previewView }, modifier = modifier)
}

@Suppress("LongParameterList")
private fun bindCameraLifecycle(
    context: Context,
    lifecycleOwner: LifecycleOwner,
    previewView: PreviewView,
    executor: ExecutorService,
    dispatchConfig: CameraFrameDispatchConfig,
    onProviderReady: (ProcessCameraProvider) -> Unit,
    onCameraBound: (Camera) -> Unit,
    onCameraUnavailable: () -> Unit,
) {
    val providerFuture = runCatching { ProcessCameraProvider.getInstance(context) }.getOrNull()
    if (providerFuture == null) {
        onCameraUnavailable()
        return
    }
    providerFuture.addListener(
        {
            if (isLifecycleOrExecutorStopped(dispatchConfig, executor)) return@addListener
            try {
                val provider = providerFuture.get()
                if (isLifecycleOrExecutorStopped(dispatchConfig, executor)) {
                    runCatching { provider.unbindAll() }
                    return@addListener
                }
                onProviderReady(provider)
                val camera =
                    bindPreviewAndAnalyzer(
                        provider = provider,
                        lifecycleOwner = lifecycleOwner,
                        previewView = previewView,
                        executor = executor,
                        dispatchConfig = dispatchConfig,
                    )
                if (camera != null) onCameraBound(camera)
            } catch (_: ExecutionException) {
                onCameraUnavailable()
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
                onCameraUnavailable()
            } catch (_: IllegalStateException) {
                onCameraUnavailable()
            } catch (_: IllegalArgumentException) {
                onCameraUnavailable()
            } catch (_: RejectedExecutionException) {
                onCameraUnavailable()
            }
        },
        ContextCompat.getMainExecutor(context),
    )
}

private fun isLifecycleOrExecutorStopped(
    dispatchConfig: CameraFrameDispatchConfig,
    executor: ExecutorService,
): Boolean = dispatchConfig.isDisposed.get() || executor.isShutdown

private fun bindPreviewAndAnalyzer(
    provider: ProcessCameraProvider,
    lifecycleOwner: LifecycleOwner,
    previewView: PreviewView,
    executor: ExecutorService,
    dispatchConfig: CameraFrameDispatchConfig,
): Camera? {
    val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
    val analysis =
        ImageAnalysis
            .Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
            .apply {
                setAnalyzer(executor) { imageProxy ->
                    processAnalyzerFrame(imageProxy, dispatchConfig)
                }
            }
    provider.unbindAll()
    if (isLifecycleOrExecutorStopped(dispatchConfig, executor)) return null
    return provider.bindToLifecycle(
        lifecycleOwner,
        CameraSelector.DEFAULT_BACK_CAMERA,
        preview,
        analysis,
    )
}

private fun shouldSkipAnalysisFrame(
    config: CameraFrameDispatchConfig,
    now: Long,
): Boolean =
    config.isDisposed.get() ||
        config.isFrozenProvider() ||
        config.isProcessing.get() ||
        now - config.lastProcessedMs.get() < FRAME_THROTTLE_MS

private fun decodeAnalyzerBitmap(imageProxy: ImageProxy): Bitmap? = try {
    ImageBitmapUtils.imageProxyToBitmap(imageProxy)
} catch (_: IllegalStateException) {
    null
} catch (_: IllegalArgumentException) {
    null
} catch (_: OutOfMemoryError) {
    null
} finally {
    imageProxy.close()
}

private fun processAnalyzerFrame(
    imageProxy: ImageProxy,
    config: CameraFrameDispatchConfig,
) {
    val now = System.currentTimeMillis()
    if (shouldSkipAnalysisFrame(config, now)) {
        imageProxy.close()
        return
    }
    val bitmap = decodeAnalyzerBitmap(imageProxy) ?: return

    if (!config.isDisposed.get() && config.isProcessing.compareAndSet(false, true)) {
        config.lastProcessedMs.set(now)
        config.scope.launch {
            try {
                if (!config.isDisposed.get()) {
                    withContext(NonCancellable) {
                        config.onFrameBitmap(bitmap)
                    }
                }
            } catch (_: CancellationException) {
                // Skip cancelled frame cleanly on teardown
            } catch (_: IllegalStateException) {
                // Skip failed frame rather than tearing down CameraX analyzer executor
            } finally {
                if (!bitmap.isRecycled) bitmap.recycle()
                config.isProcessing.set(false)
            }
        }
    } else if (!bitmap.isRecycled) {
        bitmap.recycle()
    }
}

private const val FRAME_THROTTLE_MS = 850L
