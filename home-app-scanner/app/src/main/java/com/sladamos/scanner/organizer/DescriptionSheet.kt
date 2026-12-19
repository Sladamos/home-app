package com.sladamos.scanner.organizer

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.sladamos.scanner.HomeAppLook
import com.sladamos.scanner.R

class DescriptionSheet(private val organizerController: OrganizerController, private val homeAppLook: HomeAppLook) {

    private val mostLines = 10
    private val homeAppColors = homeAppLook.homeAppColors
    private val homeAppParts = homeAppLook.homeAppParts
    private val organizerParts = OrganizerParts(homeAppLook)
    private val bottomSheet = BottomSheet(homeAppColors)

    @Composable
    fun Content(descriptionDraft: DescriptionDraft) {
        var discarding by remember { mutableStateOf(false) }
        val focusRequester = remember { FocusRequester() }
        val leave = { if (descriptionDraft.changed) discarding = true else organizerController.closeDescription() }
        bottomSheet.Content(leave) {
            LaunchedEffect(Unit) { focusRequester.requestFocus() }
            organizerParts.SheetTitle(descriptionDraft.title)
            OutlinedTextField(
                value = descriptionDraft.text,
                onValueChange = { text -> organizerController.changeDescription(text) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp).focusRequester(focusRequester),
                label = { Text(stringResource(R.string.organizer_description)) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                maxLines = mostLines,
                shape = RoundedCornerShape(14.dp),
            )
            descriptionDraft.problem?.let { problem ->
                val style = MaterialTheme.typography.bodyLarge
                Text(stringResource(problem), style = style, color = homeAppColors.warning)
            }
            homeAppParts.PrimaryButton(stringResource(R.string.save)) { organizerController.saveDescription() }
            homeAppParts.SecondaryButton(stringResource(R.string.cancel), leave)
        }
        if (discarding) {
            organizerParts.DiscardQuestion({ discarding = false }, { organizerController.closeDescription() })
        }
    }
}
