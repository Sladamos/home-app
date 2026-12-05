package com.sladamos.scanner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.lifecycleScope

class MainActivity : ComponentActivity() {

    private lateinit var scanFeedback: ScanFeedback

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        scanFeedback = ScanFeedback(this)
        val scannerTools = ScannerTools(
            PairingCodeReader(),
            IsbnBarcode(),
            ScanRelay(RelayReplyReader()),
            scanFeedback,
            BarcodeSightings(System::currentTimeMillis),
        )
        val homeAppColors = HomeAppColors()
        val homeAppTheme = HomeAppTheme(homeAppColors)
        val scannerScreen = ScannerScreen(ScannerController(scannerTools, lifecycleScope), homeAppColors)
        setContent {
            homeAppTheme.Content {
                scannerScreen.Content()
            }
        }
    }

    override fun onDestroy() {
        scanFeedback.release()
        super.onDestroy()
    }
}
