package com.sladamos.scanner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.lifecycle.lifecycleScope

class MainActivity : ComponentActivity() {

    private lateinit var scanFeedback: ScanFeedback

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        scanFeedback = ScanFeedback(this)
        val scannerTools = ScannerTools(PairingCodeReader(), IsbnBarcode(), ScanRelay(RelayReplyReader()), scanFeedback)
        val scannerScreen = ScannerScreen(ScannerController(scannerTools, lifecycleScope))
        setContent {
            MaterialTheme {
                scannerScreen.Content()
            }
        }
    }

    override fun onDestroy() {
        scanFeedback.release()
        super.onDestroy()
    }
}
