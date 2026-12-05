package com.sladamos.scanner

import android.content.Context
import android.graphics.Bitmap
import android.util.Size
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.core.content.ContextCompat

class PhotoCapture(private val photoTurn: PhotoTurn, private val photoCrop: PhotoCrop) {

    private val photoResolution = ResolutionSelector.Builder()
        .setResolutionStrategy(
            ResolutionStrategy(Size(2560, 1920), ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER),
        )
        .build()

    val useCase: ImageCapture = ImageCapture.Builder()
        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
        .setResolutionSelector(photoResolution)
        .build()

    fun take(context: Context, screenAspect: Float, taken: (Bitmap) -> Unit, failed: () -> Unit) {
        useCase.takePicture(
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    val upright = image.use { captured ->
                        photoTurn.upright(captured.toBitmap(), captured.imageInfo.rotationDegrees)
                    }
                    val shown = photoCrop.centered(PhotoSize(upright.width, upright.height), screenAspect)
                    taken(Bitmap.createBitmap(upright, shown.left, shown.top, shown.width, shown.height))
                }

                override fun onError(exception: ImageCaptureException) {
                    failed()
                }
            },
        )
    }
}
