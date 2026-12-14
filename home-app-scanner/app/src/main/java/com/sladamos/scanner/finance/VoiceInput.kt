package com.sladamos.scanner.finance

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable

class VoiceInput(private val financeController: FinanceController) {

    private val language = "pl-PL"

    @Composable
    fun listening(): () -> Unit {
        val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                val heard = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
                heard?.let { text -> financeController.dictated(text) }
            }
        }
        val recognizeSpeech = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
        return {
            try {
                launcher.launch(recognizeSpeech)
            } catch (missing: ActivityNotFoundException) {
                financeController.voiceMissing()
            }
        }
    }
}
