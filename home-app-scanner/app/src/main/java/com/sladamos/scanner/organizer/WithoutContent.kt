package com.sladamos.scanner.organizer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sladamos.scanner.HomeAppLook
import com.sladamos.scanner.R

class WithoutContent(private val homeAppLook: HomeAppLook) {

    private val homeAppColors = homeAppLook.homeAppColors

    @Composable
    fun Content(agendaView: AgendaView, emptyText: Int, onRetry: () -> Unit) {
        when (agendaView) {
            AgendaView.LOADING -> Quiet(stringResource(R.string.organizer_loading))
            AgendaView.READY -> Quiet(stringResource(emptyText))
            AgendaView.OFFLINE -> Column(
                modifier = Modifier.fillMaxWidth().padding(top = 48.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Warning(stringResource(R.string.connection_no_internet))
                homeAppLook.homeAppParts.SecondaryButton(stringResource(R.string.organizer_retry), onRetry)
            }
        }
    }

    @Composable
    fun Warning(text: String) {
        Text(text, style = MaterialTheme.typography.bodyLarge, color = homeAppColors.warning)
    }

    @Composable
    private fun Quiet(text: String) {
        Text(
            text,
            modifier = Modifier.fillMaxWidth().padding(top = 48.dp),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = homeAppColors.muted,
        )
    }
}
