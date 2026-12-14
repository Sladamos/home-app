package com.sladamos.scanner

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

class PreviousVersionButton(private val phoneUpdates: PhoneUpdates, private val homeAppParts: HomeAppParts) {

    @Composable
    fun Content() {
        val previous = phoneUpdates.updateState.previous ?: return
        homeAppParts.SecondaryButton(stringResource(R.string.go_back, previous.version.text())) {
            phoneUpdates.offerPrevious()
        }
    }
}
