package com.sladamos.scanner

import android.annotation.SuppressLint
import android.view.MotionEvent
import android.view.ViewConfiguration
import androidx.camera.core.Camera
import androidx.camera.core.FocusMeteringAction
import androidx.camera.view.PreviewView
import androidx.compose.ui.geometry.Offset
import java.util.concurrent.TimeUnit
import kotlin.math.abs

class CameraTouch(private val keepsFocus: () -> Boolean, private val marked: (CameraMark) -> Unit) {

    private val shortFocusSeconds = 5L
    private val neutralLevel = 0
    private var touchedAt = Offset.Zero
    private var startLevel = neutralLevel
    private var level = neutralLevel
    private var dragging = false

    @SuppressLint("ClickableViewAccessibility")
    fun attach(previewView: PreviewView, camera: Camera) {
        val touchSlop = ViewConfiguration.get(previewView.context).scaledTouchSlop
        val brightnessRange = brightnessRangeOf(camera)
        level = camera.cameraInfo.exposureState.exposureCompensationIndex
        previewView.setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    touchedAt = Offset(event.x, event.y)
                    startLevel = level
                    dragging = false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dragged = event.x - touchedAt.x
                    dragging = dragging || abs(dragged) > touchSlop
                    if (dragging) {
                        dragBrightness(camera, brightnessRange, dragged / view.width.coerceAtLeast(1))
                    }
                }
                MotionEvent.ACTION_UP -> {
                    if (dragging) {
                        val dragged = event.x - touchedAt.x
                        dragBrightness(camera, brightnessRange, dragged / view.width.coerceAtLeast(1))
                    } else {
                        changeBrightness(camera, neutralLevel)
                        focus(previewView, camera)
                        val brightnessPlace =
                            if (brightnessRange.adjustable()) brightnessRange.placeOf(level) else null
                        marked(CameraMark(touchedAt, brightnessPlace))
                        view.performClick()
                    }
                }
            }
            true
        }
    }

    private fun brightnessRangeOf(camera: Camera): BrightnessRange {
        val exposureState = camera.cameraInfo.exposureState
        if (!exposureState.isExposureCompensationSupported) {
            return BrightnessRange(neutralLevel, neutralLevel)
        }
        val levels = exposureState.exposureCompensationRange
        return BrightnessRange(levels.lower, levels.upper)
    }

    private fun dragBrightness(camera: Camera, brightnessRange: BrightnessRange, draggedPart: Float) {
        if (brightnessRange.adjustable()) {
            changeBrightness(camera, brightnessRange.levelAfterDrag(startLevel, draggedPart))
            marked(CameraMark(touchedAt, brightnessRange.placeOf(level)))
        }
    }

    private fun changeBrightness(camera: Camera, newLevel: Int) {
        if (newLevel != level) {
            level = newLevel
            camera.cameraControl.setExposureCompensationIndex(newLevel)
        }
    }

    private fun focus(previewView: PreviewView, camera: Camera) {
        val meteringPoint = previewView.meteringPointFactory.createPoint(touchedAt.x, touchedAt.y)
        val focusAction = FocusMeteringAction.Builder(
            meteringPoint,
            FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE,
        )
        if (keepsFocus()) {
            focusAction.disableAutoCancel()
        } else {
            focusAction.setAutoCancelDuration(shortFocusSeconds, TimeUnit.SECONDS)
        }
        camera.cameraControl.startFocusAndMetering(focusAction.build())
    }
}
