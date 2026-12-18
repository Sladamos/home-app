package com.sladamos.scanner.organizer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sladamos.scanner.HomeAppColors
import com.sladamos.scanner.R
import kotlinx.coroutines.delay

class OrganizerToastBar(
    private val organizerController: OrganizerController,
    private val homeAppColors: HomeAppColors,
) {

    private val shownMillis = 7_000L
    private val barShape = RoundedCornerShape(14.dp)

    @Composable
    fun Content(modifier: Modifier) {
        val organizerState = organizerController.organizerState
        val toast = organizerState.toast ?: return
        val agendaText = AgendaText(LocalResources.current, organizerState.today)
        val text = toast.date?.let { date -> stringResource(toast.text, agendaText.fullDay(date)) }
            ?: stringResource(toast.text)
        LaunchedEffect(toast) {
            delay(shownMillis)
            organizerController.hideToast()
        }
        Row(
            modifier = modifier.fillMaxWidth()
                .heightIn(min = 56.dp)
                .background(homeAppColors.text, barShape)
                .padding(start = 18.dp, end = 8.dp, top = 4.dp, bottom = 4.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                color = homeAppColors.surface,
            )
            if (toast.undo != null) {
                TextButton(onClick = { organizerController.undo() }) {
                    Text(
                        stringResource(R.string.organizer_undo),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = homeAppColors.onText,
                    )
                }
            }
        }
    }
}
