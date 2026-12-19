package com.sladamos.scanner.organizer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.sladamos.scanner.HomeAppLook
import com.sladamos.scanner.R
import java.time.LocalTime

class HourPicker(private val homeAppLook: HomeAppLook) {

    private val homeAppColors = homeAppLook.homeAppColors
    private val homeAppParts = homeAppLook.homeAppParts
    private val firstShown = LocalTime.of(12, 0)

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun Content(selected: LocalTime?, onClose: () -> Unit, onPick: (LocalTime?) -> Unit) {
        val shown = selected ?: firstShown
        val timePickerState = rememberTimePickerState(shown.hour, shown.minute, true)
        val colors = TimePickerDefaults.colors(
            clockDialColor = homeAppColors.surface,
            clockDialSelectedContentColor = homeAppColors.onPrimary,
            clockDialContentColor = homeAppColors.text,
            selectorColor = homeAppColors.accent,
            timeSelectorSelectedContainerColor = homeAppColors.accent,
            timeSelectorSelectedContentColor = homeAppColors.onPrimary,
            timeSelectorContainerColor = homeAppColors.surface,
            timeSelectorContentColor = homeAppColors.text,
        )
        Dialog(onDismissRequest = onClose) {
            Surface(shape = RoundedCornerShape(28.dp), color = homeAppColors.raisedSurface) {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TimePicker(state = timePickerState, colors = colors)
                    if (selected != null) {
                        homeAppParts.SecondaryButton(stringResource(R.string.organizer_without_hour)) { onPick(null) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.weight(1f)) {
                            homeAppParts.SecondaryButton(stringResource(R.string.cancel), onClose)
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            homeAppParts.PrimaryButton(stringResource(R.string.ok)) {
                                onPick(LocalTime.of(timePickerState.hour, timePickerState.minute))
                            }
                        }
                    }
                }
            }
        }
    }
}
