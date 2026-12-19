package com.sladamos.scanner.organizer.note

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sladamos.scanner.HomeAppLook
import com.sladamos.scanner.R
import com.sladamos.scanner.WhileVisible
import com.sladamos.scanner.organizer.AgendaView

class NotesBoard(
    private val notesController: NotesController,
    private val homeAppLook: HomeAppLook,
) {

    private val repeatMillis = 60_000L
    private val offlineRepeatMillis = 10_000L
    private val mostLines = 10
    private val homeAppColors = homeAppLook.homeAppColors
    private val whileVisible = WhileVisible()
    private val notePaper = NotePaper()
    private val noteSheet = NoteSheet(notesController, notePaper, homeAppLook)

    @Composable
    fun Content(modifier: Modifier) {
        val notesState = notesController.notesState
        val offline = notesState.agendaView == AgendaView.OFFLINE
        whileVisible.Repeat(if (offline) offlineRepeatMillis else repeatMillis) { notesController.refresh() }
        Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            notesState.notice?.let { notice -> Warning(stringResource(notice)) }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (notesState.shownNotes.isEmpty()) {
                    WithoutNotes(notesState.agendaView)
                } else {
                    Papers(notesState.shownNotes, offline)
                }
            }
            homeAppLook.homeAppParts.PrimaryButton(stringResource(R.string.note_new)) { notesController.openNew() }
        }
        notesState.draft?.let { noteDraft -> noteSheet.Content(noteDraft) }
    }

    @Composable
    private fun Papers(shownNotes: List<ShownNote>, offline: Boolean) {
        Row(
            modifier = Modifier.fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 4.dp, end = 4.dp, top = 12.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            listOf(0, 1).forEach { side ->
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                    shownNotes.filterIndexed { index, _ -> index % 2 == side }.forEach { shownNote ->
                        key(shownNote.stickyNote.id) { Paper(shownNote.stickyNote, offline && shownNote.waits) }
                    }
                }
            }
        }
    }

    @Composable
    private fun Paper(stickyNote: StickyNote, waits: Boolean) {
        val paper = Modifier.fillMaxWidth().rotate(notePaper.tiltOf(stickyNote.id))
        Box(modifier = paper) {
            Column(
                modifier = notePaper.sheet(Modifier.fillMaxWidth(), stickyNote.colour.paper)
                    .clickable(role = Role.Button) { notesController.open(stickyNote) }
                    .heightIn(min = 96.dp)
                    .padding(start = 14.dp, end = 14.dp, top = 18.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    stickyNote.text,
                    fontFamily = notePaper.handwriting,
                    fontSize = 20.sp,
                    lineHeight = 25.sp,
                    color = notePaper.ink,
                    maxLines = mostLines,
                    overflow = TextOverflow.Ellipsis,
                )
                if (waits) {
                    Text(
                        stringResource(R.string.note_waits),
                        style = MaterialTheme.typography.labelMedium,
                        color = notePaper.ink,
                    )
                }
            }
            notePaper.Tape(Modifier.align(Alignment.TopCenter).offset(y = (-9).dp))
        }
    }

    @Composable
    private fun WithoutNotes(agendaView: AgendaView) {
        when (agendaView) {
            AgendaView.LOADING -> Quiet(stringResource(R.string.organizer_loading))
            AgendaView.READY -> Quiet(stringResource(R.string.note_none))
            AgendaView.OFFLINE -> Column(
                modifier = Modifier.fillMaxWidth().padding(top = 48.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Warning(stringResource(R.string.connection_no_internet))
                homeAppLook.homeAppParts.SecondaryButton(stringResource(R.string.organizer_retry)) {
                    notesController.readAgain()
                }
            }
        }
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

    @Composable
    private fun Warning(text: String) {
        Text(text, style = MaterialTheme.typography.bodyLarge, color = homeAppColors.warning)
    }
}
