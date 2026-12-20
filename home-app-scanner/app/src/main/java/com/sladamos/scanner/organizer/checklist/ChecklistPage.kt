package com.sladamos.scanner.organizer.checklist

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.sladamos.scanner.HomeAppLook
import com.sladamos.scanner.PageHeader
import com.sladamos.scanner.R
import com.sladamos.scanner.organizer.AgendaRows
import com.sladamos.scanner.organizer.AgendaView
import com.sladamos.scanner.organizer.OrganizerParts
import com.sladamos.scanner.organizer.WithoutContent

class ChecklistPage(
    private val checklistsController: ChecklistsController,
    private val pageHeader: PageHeader,
    private val homeAppLook: HomeAppLook,
) {

    private val mostCharacters = 200
    private val fieldShape = RoundedCornerShape(14.dp)
    private val homeAppColors = homeAppLook.homeAppColors
    private val agendaRows = AgendaRows(homeAppLook)
    private val checklistRows = ChecklistRows(homeAppColors)
    private val organizerParts = OrganizerParts(homeAppLook)
    private val withoutContent = WithoutContent(homeAppLook)
    private val checklistToastBar = ChecklistToastBar(checklistsController, homeAppColors)

    @Composable
    fun Content(checklist: Checklist, onClose: () -> Unit) {
        var text by rememberSaveable(checklist.id) { mutableStateOf("") }
        var asking by rememberSaveable { mutableStateOf(false) }
        var added by remember { mutableIntStateOf(0) }
        val goBack = { if (text.isBlank()) onClose() else asking = true }
        val add = {
            if (text.isNotBlank()) {
                checklistsController.add(checklist, text)
                text = ""
                added++
            }
        }
        BackHandler(onBack = goBack)
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            pageHeader.Page(checklist.name, goBack)
            checklistsController.checklistsState.notice?.let { notice ->
                withoutContent.Warning(stringResource(notice))
            }
            Items(checklist, added, Modifier.weight(1f))
            checklistToastBar.Content(Modifier)
            NewItem(text, { written -> text = written.take(mostCharacters) }, add)
            Finish(checklist, onClose)
        }
        if (asking) {
            organizerParts.DiscardQuestion({ asking = false }, onClose)
        }
    }

    @Composable
    private fun Items(checklist: Checklist, added: Int, modifier: Modifier) {
        val checklistsState = checklistsController.checklistsState
        val offline = checklistsState.agendaView == AgendaView.OFFLINE
        val waiting = checklist.waitingItems()
        val checked = checklist.checkedItems()
        val lazyListState = rememberLazyListState()
        LaunchedEffect(added) {
            if (added > 0 && waiting.isNotEmpty()) {
                lazyListState.animateScrollToItem(waiting.lastIndex)
            }
        }
        val row: @Composable (ChecklistItem) -> Unit = { checklistItem ->
            val waits = offline && checklistItem.id in checklistsState.waitingItems
            checklistRows.Item(checklistItem, waits) { checklistsController.tick(checklist, checklistItem) }
        }
        LazyColumn(
            modifier = modifier.fillMaxWidth(),
            state = lazyListState,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(waiting) { checklistItem -> row(checklistItem) }
            if (checked.isNotEmpty()) {
                item {
                    agendaRows.Heading(stringResource(R.string.checklist_ticked), homeAppColors.muted, checked.size)
                }
                items(checked) { checklistItem -> row(checklistItem) }
            }
        }
    }

    @Composable
    private fun NewItem(text: String, onWrite: (String) -> Unit, onAdd: () -> Unit) {
        OutlinedTextField(
            value = text,
            onValueChange = onWrite,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(stringResource(R.string.checklist_add)) },
            trailingIcon = {
                homeAppLook.homeAppParts.IconButton(R.drawable.ic_add, stringResource(R.string.checklist_add), onAdd)
            },
            keyboardOptions =
                KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onAdd() }),
            singleLine = true,
            shape = fieldShape,
        )
    }

    @Composable
    private fun Finish(checklist: Checklist, onClose: () -> Unit) {
        val homeAppParts = homeAppLook.homeAppParts
        val restart = { checklistsController.restart(checklist) }
        when {
            checklist.kind == ChecklistKind.ONE_TIME && checklist.finished() -> {
                homeAppParts.PrimaryButton(stringResource(R.string.checklist_archive)) {
                    checklistsController.archive(checklist)
                    onClose()
                }
            }
            checklist.kind == ChecklistKind.ONE_TIME || checklist.checkedItems().isEmpty() -> Unit
            checklist.finished() -> {
                homeAppParts.PrimaryButton(stringResource(R.string.checklist_restart), restart)
            }
            else -> homeAppParts.SecondaryButton(stringResource(R.string.checklist_restart), restart)
        }
    }
}
