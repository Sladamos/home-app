package com.sladamos.scanner.organizer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sladamos.scanner.AppNavigation
import com.sladamos.scanner.AppPage
import com.sladamos.scanner.HomeAppLook
import com.sladamos.scanner.PageHeader
import com.sladamos.scanner.R
import com.sladamos.scanner.VoiceInput
import com.sladamos.scanner.WhileVisible

class OrganizerScreen(
    private val organizerController: OrganizerController,
    private val appNavigation: AppNavigation,
    private val pageHeader: PageHeader,
    private val homeAppLook: HomeAppLook,
) {

    private val repeatMillis = 60_000L
    private val offlineRepeatMillis = 10_000L
    private val fieldShape = RoundedCornerShape(14.dp)
    private val homeAppColors = homeAppLook.homeAppColors
    private val whileVisible = WhileVisible()
    private val voiceInput = VoiceInput(organizerController)
    private val agendaRows = AgendaRows(homeAppLook)
    private val taskSheets = TaskSheets(organizerController, homeAppLook)
    private val organizerToastBar = OrganizerToastBar(organizerController, homeAppColors)

    @Composable
    fun Content() {
        var openedTask by remember { mutableStateOf<OpenedTask?>(null) }
        var openedDone by remember { mutableStateOf<DoneTask?>(null) }
        val goBack = { appNavigation.open(AppPage.START) }
        BackHandler(onBack = goBack)
        val offline = organizerController.organizerState.agendaView == AgendaView.OFFLINE
        whileVisible.Repeat(if (offline) offlineRepeatMillis else repeatMillis) { organizerController.refresh() }
        Box(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                pageHeader.Page(stringResource(R.string.organizer), goBack)
                Writing()
                Tasks({ opened -> openedTask = opened }, { opened -> openedDone = opened })
            }
            if (organizerController.organizerState.changing) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                    color = homeAppColors.accent,
                    trackColor = homeAppColors.raisedSurface,
                )
            }
            organizerToastBar.Content(Modifier.align(Alignment.BottomCenter).padding(16.dp))
        }
        openedTask?.let { opened -> taskSheets.Content(opened) { next -> openedTask = next } }
        openedDone?.let { doneTask -> taskSheets.Done(doneTask) { openedDone = null } }
    }

    @Composable
    private fun Writing() {
        val organizerState = organizerController.organizerState
        val listen = voiceInput.listening()
        OutlinedTextField(
            value = organizerState.text,
            onValueChange = { written -> organizerController.write(written) },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(stringResource(R.string.organizer_example)) },
            trailingIcon = {
                homeAppLook.homeAppParts.IconButton(R.drawable.ic_mic, stringResource(R.string.dictate), listen)
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { organizerController.save() }),
            singleLine = true,
            shape = fieldShape,
        )
        if (organizerState.text.isNotBlank()) {
            homeAppLook.homeAppParts.PrimaryButton(stringResource(R.string.save)) { organizerController.save() }
        }
        organizerState.notice?.let { notice -> Warning(stringResource(notice.text)) }
    }

    @Composable
    private fun Tasks(onOpen: (OpenedTask?) -> Unit, onOpenDone: (DoneTask) -> Unit) {
        val organizerState = organizerController.organizerState
        val agendaText = AgendaText(LocalResources.current, organizerState.today)
        val agenda = organizerState.agenda
        val fromPhone = stringResource(R.string.organizer_from_phone)
        val overdue = stringResource(R.string.organizer_overdue)
        val undated = stringResource(R.string.organizer_undated)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            sentences(fromPhone, organizerState.sentences, agenda?.waiting.orEmpty())
            if (agenda == null) {
                item { WithoutAgenda(organizerState.agendaView) }
            } else {
                val agendaSections = AgendaSections(agenda, organizerState.today)
                overdue(overdue, agendaSections.overdue, agendaText, onOpen)
                days(agendaSections.days, agendaText, onOpen, onOpenDone)
                undated(undated, agendaSections.undated, agendaText, onOpen)
                val nothing = agenda.tasks.isEmpty() && agenda.doneToday.isEmpty()
                if (nothing && agenda.waiting.isEmpty() && organizerState.sentences.isEmpty()) {
                    item { Centered(stringResource(R.string.organizer_empty)) }
                }
            }
        }
    }

    private fun LazyListScope.sentences(
        heading: String,
        writtenSentences: List<WrittenSentence>,
        waitingSentences: List<WaitingSentence>,
    ) {
        if (writtenSentences.isEmpty() && waitingSentences.isEmpty()) {
            return
        }
        item { agendaRows.Heading(heading, homeAppColors.muted, null) }
        items(writtenSentences) { writtenSentence -> agendaRows.Sentence(writtenSentence.text, false) }
        items(waitingSentences) { waitingSentence -> agendaRows.Sentence(waitingSentence.text, true) }
    }

    private fun LazyListScope.overdue(
        heading: String,
        agendaTasks: List<AgendaTask>,
        agendaText: AgendaText,
        onOpen: (OpenedTask?) -> Unit,
    ) {
        if (agendaTasks.isEmpty()) {
            return
        }
        item { agendaRows.Heading(heading, homeAppColors.error, agendaTasks.size) }
        items(agendaTasks) { agendaTask ->
            val taskActions = TaskActions(
                { onOpen(OpenedTask(agendaTask, OpenedSheet.DETAILS)) },
                { onOpen(OpenedTask(agendaTask, OpenedSheet.MOVE)) },
                { taskSheets.finish(agendaTask, onOpen) },
            )
            agendaRows.Overdue(agendaTask, agendaText, taskActions)
        }
    }

    private fun LazyListScope.days(
        agendaDays: List<AgendaDay>,
        agendaText: AgendaText,
        onOpen: (OpenedTask?) -> Unit,
        onOpenDone: (DoneTask) -> Unit,
    ) {
        val today = organizerController.organizerState.today
        agendaDays.forEach { agendaDay ->
            val color = if (agendaDay.date == today) homeAppColors.text else homeAppColors.muted
            item { agendaRows.Heading(agendaText.heading(agendaDay.date), color, null) }
            items(agendaDay.tasks) { agendaTask ->
                agendaRows.Task(agendaTask, agendaText) { onOpen(OpenedTask(agendaTask, OpenedSheet.DETAILS)) }
            }
            items(agendaDay.done) { doneTask -> agendaRows.Done(doneTask) { onOpenDone(doneTask) } }
        }
    }

    private fun LazyListScope.undated(
        heading: String,
        agendaTasks: List<AgendaTask>,
        agendaText: AgendaText,
        onOpen: (OpenedTask?) -> Unit,
    ) {
        if (agendaTasks.isEmpty()) {
            return
        }
        item { agendaRows.Heading(heading, homeAppColors.muted, null) }
        items(agendaTasks) { agendaTask ->
            agendaRows.Task(agendaTask, agendaText) { onOpen(OpenedTask(agendaTask, OpenedSheet.DETAILS)) }
        }
    }

    @Composable
    private fun WithoutAgenda(agendaView: AgendaView) {
        when (agendaView) {
            AgendaView.LOADING -> Centered(stringResource(R.string.organizer_loading))
            AgendaView.READY -> Unit
            AgendaView.OFFLINE -> Column(
                modifier = Modifier.fillMaxWidth().padding(top = 48.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Warning(stringResource(R.string.connection_no_internet))
                homeAppLook.homeAppParts.SecondaryButton(stringResource(R.string.organizer_retry)) {
                    organizerController.readAgain()
                }
            }
        }
    }

    @Composable
    private fun Centered(text: String) {
        Text(
            text,
            modifier = Modifier.fillMaxWidth().padding(top = 48.dp),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = homeAppColors.muted,
        )
    }

    @Composable
    private fun Warning(text: String) {
        Text(text, style = MaterialTheme.typography.bodyLarge, color = homeAppColors.warning)
    }
}
