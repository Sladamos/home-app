package com.sladamos.scanner

import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.util.concurrent.Executors
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

class CameraPreview(
    private val barcodeListener: (String) -> Unit,
    private val photoCapture: PhotoCapture,
    private val photographing: () -> Boolean,
) {

    private val focusRingSize = 72.dp
    private val focusRingWidth = 2.dp
    private val markMillis = 2_000L
    private val brightnessScale = BrightnessScale()

    @Composable
    fun Content(modifier: Modifier) {
        val context = LocalContext.current
        val lifecycleOwner = LocalLifecycleOwner.current
        val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
        val barcodeAnalyzer = remember { BarcodeAnalyzer(barcodeListener) }
        val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }
        var cameraMark by remember { mutableStateOf<CameraMark?>(null) }
        val cameraTouch = remember { CameraTouch(photographing) { mark -> cameraMark = mark } }
        LaunchedEffect(cameraMark) {
            if (cameraMark != null) {
                delay(markMillis)
                cameraMark = null
            }
        }
        DisposableEffect(lifecycleOwner) {
            onDispose {
                if (cameraProviderFuture.isDone) {
                    cameraProviderFuture.get().unbindAll()
                }
                barcodeAnalyzer.close()
                analysisExecutor.shutdown()
            }
        }
        Box(modifier = modifier) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { viewContext ->
                    val previewView = PreviewView(viewContext)
                    cameraProviderFuture.addListener(
                        {
                            val cameraProvider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build()
                            preview.surfaceProvider = previewView.surfaceProvider
                            val imageAnalysis = ImageAnalysis.Builder()
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()
                            imageAnalysis.setAnalyzer(analysisExecutor, barcodeAnalyzer)
                            cameraProvider.unbindAll()
                            val camera = cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                imageAnalysis,
                                photoCapture.useCase,
                            )
                            cameraTouch.attach(previewView, camera)
                        },
                        ContextCompat.getMainExecutor(viewContext),
                    )
                    previewView
                },
            )
            cameraMark?.let { mark ->
                FocusRing(mark.point)
                mark.brightnessPlace?.let { place -> brightnessScale.Content(mark.point, place) }
            }
        }
    }

    @Composable
    private fun FocusRing(tapped: Offset) {
        val ringRadiusPx = with(LocalDensity.current) { focusRingSize.toPx() / 2 }
        val ringCorner = IntOffset((tapped.x - ringRadiusPx).roundToInt(), (tapped.y - ringRadiusPx).roundToInt())
        Box(
            modifier = Modifier
                .offset { ringCorner }
                .size(focusRingSize)
                .border(focusRingWidth, Color.White, CircleShape),
        )
    }
}
