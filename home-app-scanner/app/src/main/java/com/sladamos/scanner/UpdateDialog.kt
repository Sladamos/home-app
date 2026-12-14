package com.sladamos.scanner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

class UpdateDialog(private val phoneUpdates: PhoneUpdates, private val homeAppColors: HomeAppColors) {

    private val homeAppParts = HomeAppParts(homeAppColors)

    private val fullPercent = 100f

    @Composable
    fun Content() {
        val updateState = phoneUpdates.updateState
        val phoneRelease = updateState.offer ?: return
        val downloadPercent = updateState.downloadPercent
        Dialog(onDismissRequest = { if (downloadPercent == null) phoneUpdates.later() }) {
            Surface(shape = RoundedCornerShape(24.dp), color = homeAppColors.surface) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    homeAppParts.Hamster(72.dp)
                    Text(
                        stringResource(if (updateState.goingBack) R.string.go_back_title else R.string.update_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = homeAppColors.text,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        updateText(updateState, phoneRelease),
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (updateState.failed) homeAppColors.error else homeAppColors.muted,
                        textAlign = TextAlign.Center,
                    )
                    if (downloadPercent != null) {
                        LinearProgressIndicator(
                            progress = { downloadPercent / fullPercent },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                            color = homeAppColors.accent,
                            trackColor = homeAppColors.raisedSurface,
                        )
                    } else {
                        val install = if (updateState.goingBack) R.string.go_back_sure else R.string.update_install
                        val leave = if (updateState.goingBack) R.string.cancel else R.string.update_later
                        homeAppParts.PrimaryButton(stringResource(install)) { phoneUpdates.update() }
                        homeAppParts.SecondaryButton(stringResource(leave)) { phoneUpdates.later() }
                    }
                }
            }
        }
    }

    @Composable
    private fun updateText(updateState: UpdateState, phoneRelease: PhoneRelease): String {
        val downloadPercent = updateState.downloadPercent
        if (updateState.failed) {
            return stringResource(if (updateState.goingBack) R.string.go_back_failed else R.string.update_failed)
        }
        if (downloadPercent != null) {
            val downloading = if (updateState.goingBack) R.string.go_back_downloading else R.string.update_downloading
            return stringResource(downloading, downloadPercent)
        }
        val ready = if (updateState.goingBack) R.string.go_back_ready else R.string.update_ready
        return stringResource(ready, phoneRelease.version.text())
    }
}
