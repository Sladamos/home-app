package com.sladamos.scanner

import android.annotation.SuppressLint
import android.view.MotionEvent
import androidx.camera.core.Camera
import androidx.camera.core.FocusMeteringAction
import androidx.camera.view.PreviewView
import androidx.compose.ui.geometry.Offset
import java.util.concurrent.TimeUnit

class TapToFocus(private val focusTapped: (Offset) -> Unit) {

    private val keepFocusSeconds = 5L

    @SuppressLint("ClickableViewAccessibility")
    fun attach(previewView: PreviewView, camera: Camera) {
        previewView.setOnTouchListener { view, event ->
            if (event.action == MotionEvent.ACTION_UP) {
                focus(previewView, camera, Offset(event.x, event.y))
                view.performClick()
            }
            true
        }
    }

    private fun focus(previewView: PreviewView, camera: Camera, tapped: Offset) {
        val meteringPoint = previewView.meteringPointFactory.createPoint(tapped.x, tapped.y)
        val focusAction = FocusMeteringAction.Builder(
            meteringPoint,
            FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE,
        )
            .setAutoCancelDuration(keepFocusSeconds, TimeUnit.SECONDS)
            .build()
        camera.cameraControl.startFocusAndMetering(focusAction)
        focusTapped(tapped)
    }
}
