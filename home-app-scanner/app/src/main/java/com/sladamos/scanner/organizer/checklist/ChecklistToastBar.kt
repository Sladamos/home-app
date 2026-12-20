package com.sladamos.scanner.organizer.checklist

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.sladamos.scanner.HomeAppColors
import com.sladamos.scanner.organizer.BarMessage
import com.sladamos.scanner.organizer.OrganizerToastBar

class ChecklistToastBar(
    private val checklistsController: ChecklistsController,
    homeAppColors: HomeAppColors,
) {

    private val organizerToastBar = OrganizerToastBar(homeAppColors)

    @Composable
    fun Content(modifier: Modifier) {
        val toast = checklistsController.checklistsState.toast ?: return
        val text = toast.name?.let { name -> stringResource(toast.text, name) } ?: stringResource(toast.text)
        val undo = toast.undo?.let { { checklistsController.undo() } }
        organizerToastBar.Content(modifier, toast, BarMessage(text, undo) { checklistsController.hideToast() })
    }
}
