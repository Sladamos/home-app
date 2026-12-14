package com.sladamos.scanner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sladamos.scanner.connection.ConnectionController

class WaitingScreen(
    private val connectionController: ConnectionController,
    private val whileVisible: WhileVisible,
    private val homeAppLook: HomeAppLook,
) {

    private val refreshMillis = 2_000L

    @Composable
    fun Content(number: String) {
        whileVisible.Repeat(refreshMillis) { connectionController.refresh() }
        Column(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
        ) {
            Text(
                stringResource(R.string.waiting_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = homeAppLook.homeAppColors.text,
            )
            Text(
                number,
                style = MaterialTheme.typography.displayLarge,
                fontWeight = FontWeight.Bold,
                color = homeAppLook.homeAppColors.accent,
            )
            homeAppLook.homeAppParts.SecondaryButton(stringResource(R.string.cancel)) { connectionController.disconnect() }
        }
    }
}
