package com.sladamos.scanner

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.VibrationEffect
import android.os.Vibrator

class ScanFeedback(context: Context) {

    private val volume = 80
    private val beepMillis = 150
    private val vibrationMillis = 80L
    private val toneGenerator = ToneGenerator(AudioManager.STREAM_NOTIFICATION, volume)
    private val vibrator: Vibrator? = context.getSystemService(Vibrator::class.java)

    fun scanned() {
        toneGenerator.startTone(ToneGenerator.TONE_PROP_BEEP, beepMillis)
        vibrator?.vibrate(VibrationEffect.createOneShot(vibrationMillis, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    fun paired() {
        toneGenerator.startTone(ToneGenerator.TONE_PROP_ACK, beepMillis)
    }

    fun release() {
        toneGenerator.release()
    }
}
