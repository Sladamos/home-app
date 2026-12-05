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
    private val pairedVibration = longArrayOf(0L, 60L, 80L, 60L)
    private val inLibraryVibration = longArrayOf(0L, 250L)
    private val noRepeat = -1
    private var toneGenerator: ToneGenerator? = null
    private val vibrator: Vibrator? = context.getSystemService(Vibrator::class.java)

    fun scanned() {
        beep(ToneGenerator.TONE_PROP_BEEP)
        vibrator?.vibrate(VibrationEffect.createOneShot(vibrationMillis, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    fun paired() {
        beep(ToneGenerator.TONE_PROP_ACK)
        vibrator?.vibrate(VibrationEffect.createWaveform(pairedVibration, noRepeat))
    }

    fun alreadyInLibrary() {
        beep(ToneGenerator.TONE_PROP_NACK)
        vibrator?.vibrate(VibrationEffect.createWaveform(inLibraryVibration, noRepeat))
    }

    fun release() {
        toneGenerator?.release()
        toneGenerator = null
    }

    private fun beep(tone: Int) {
        toneGeneratorOrNull()?.startTone(tone, beepMillis)
    }

    private fun toneGeneratorOrNull(): ToneGenerator? {
        if (toneGenerator == null) {
            toneGenerator = try {
                ToneGenerator(AudioManager.STREAM_NOTIFICATION, volume)
            } catch (audioUnavailable: RuntimeException) {
                null
            }
        }
        return toneGenerator
    }
}
