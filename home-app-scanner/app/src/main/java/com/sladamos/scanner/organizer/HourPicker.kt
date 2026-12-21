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
import androidx.compose.material3.TimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
    private val typedField = TypedField(R.string.organizer_type_hour, R.string.organizer_hour_example)
    private val nothingTyped = TypedText(TypedHourReader())
    private val firstShown = LocalTime.of(12, 0)

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun Content(selected: LocalTime?, onClose: () -> Unit, onPick: (LocalTime?) -> Unit) {
        val shown = selected ?: firstShown
        var timePickerState by remember { mutableStateOf(clockAt(shown)) }
        var clockTyping by remember { mutableStateOf(ClockTyping(nothingTyped, shown)) }
        val clock = { LocalTime.of(timePickerState.hour, timePickerState.minute) }
        val confirm = {
            val typedText = clockTyping.on(clock())
            val picked = if (typedText.empty) clock() else typedText.value
            if (picked == null) clockTyping = clockTyping.refuse() else onPick(picked)
        }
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
                    typedField.Content(clockTyping.on(clock()), { typed ->
                        clockTyping = ClockTyping(nothingTyped, clock()).type(typed.text)
                        if (clockTyping.clock != clock()) timePickerState = clockAt(clockTyping.clock)
                    }, confirm)
                    TimePicker(state = timePickerState, colors = colors)
                    if (selected != null) {
                        homeAppParts.SecondaryButton(stringResource(R.string.organizer_without_hour)) { onPick(null) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.weight(1f)) {
                            homeAppParts.SecondaryButton(stringResource(R.string.cancel), onClose)
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            homeAppParts.PrimaryButton(stringResource(R.string.ok), confirm)
                        }
                    }
                }
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    private fun clockAt(hour: LocalTime) = TimePickerState(hour.hour, hour.minute, true)
}
