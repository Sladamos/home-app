package com.sladamos.scanner.organizer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.sladamos.scanner.HomeAppLook
import com.sladamos.scanner.R
import java.time.LocalDate

class TaskSheets(private val organizerController: OrganizerController, private val homeAppLook: HomeAppLook) {

    private val homeAppColors = homeAppLook.homeAppColors
    private val homeAppParts = homeAppLook.homeAppParts
    private val organizerParts = OrganizerParts(homeAppLook)
    private val bottomSheet = BottomSheet(homeAppColors)
    private val monthPicker = MonthPicker(homeAppLook)
    private val moveSheet = MoveSheet(organizerController, homeAppLook)
    private val labelWidth = 120.dp

    @Composable
    fun Content(openedTask: OpenedTask, onOpen: (OpenedTask?) -> Unit) {
        val agendaTask = openedTask.agendaTask
        val close = { onOpen(null) }
        when (openedTask.openedSheet) {
            OpenedSheet.DETAILS -> Details(agendaTask, onOpen)
            OpenedSheet.NEXT -> NextDate(agendaTask, close)
            OpenedSheet.MOVE -> moveSheet.Content(agendaTask, close)
        }
    }

    @Composable
    fun Done(doneTask: DoneTask, onClose: () -> Unit) {
        bottomSheet.Content(onClose) {
            Text(
                doneTask.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textDecoration = TextDecoration.LineThrough,
                color = homeAppColors.text,
            )
            homeAppParts.SecondaryButton(stringResource(R.string.organizer_undo_completion)) {
                organizerController.undoCompletion(doneTask)
                onClose()
            }
        }
    }

    fun finish(agendaTask: AgendaTask, onOpen: (OpenedTask?) -> Unit) {
        if (agendaTask.nextDate == null) {
            organizerController.finish(agendaTask)
            onOpen(null)
        } else {
            onOpen(OpenedTask(agendaTask, OpenedSheet.NEXT))
        }
    }

    @Composable
    private fun Details(agendaTask: AgendaTask, onOpen: (OpenedTask?) -> Unit) {
        bottomSheet.Content({ onOpen(null) }) {
            organizerParts.SheetTitle(agendaTask.title)
            Facts(agendaTask)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                homeAppParts.PrimaryButton(stringResource(R.string.organizer_mark_done)) { finish(agendaTask, onOpen) }
                val moving = if (agendaTask.due == null) R.string.organizer_set_due else R.string.organizer_change_due
                homeAppParts.SecondaryButton(stringResource(moving)) {
                    onOpen(OpenedTask(agendaTask, OpenedSheet.MOVE))
                }
                val described = agendaTask.description.isNotBlank()
                val describing =
                    if (described) R.string.organizer_change_description else R.string.organizer_add_description
                homeAppParts.SecondaryButton(stringResource(describing)) {
                    organizerController.openDescription(agendaTask)
                    onOpen(null)
                }
            }
        }
    }

    @Composable
    private fun Facts(agendaTask: AgendaTask) {
        val organizerState = organizerController.organizerState
        val agendaText = AgendaText(LocalResources.current, organizerState.today)
        val due = agendaTask.due
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val undated = stringResource(R.string.organizer_undated)
            Fact(R.string.organizer_due, due?.let { date -> agendaText.due(date) } ?: undated)
            agendaTask.recurrence?.let { recurrence ->
                Fact(R.string.organizer_recurrence, agendaText.recurrence(agendaTask, recurrence))
            }
            agendaTask.lastDoneOn?.let { date -> Fact(R.string.organizer_last_done, agendaText.daysAgo(date)) }
            val usualHour = organizerState.agenda?.reminderHour
            if (due != null && usualHour != null) {
                agendaTask.reminder?.let { reminder ->
                    Fact(R.string.organizer_reminder, agendaText.reminder(reminder, due, usualHour))
                }
            }
            if (agendaTask.description.isNotBlank()) {
                Fact(R.string.organizer_description, agendaTask.description)
            }
        }
    }

    @Composable
    private fun Fact(label: Int, value: String) {
        val agendaText = AgendaText(LocalResources.current, organizerController.organizerState.today)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                stringResource(label),
                modifier = Modifier.width(labelWidth),
                style = MaterialTheme.typography.bodyLarge,
                color = homeAppColors.muted,
            )
            Text(agendaText.capital(value), style = MaterialTheme.typography.bodyLarge, color = homeAppColors.text)
        }
    }

    @Composable
    private fun NextDate(agendaTask: AgendaTask, onClose: () -> Unit) {
        val calculated = agendaTask.nextDate ?: return
        var date by remember(agendaTask) { mutableStateOf(calculated) }
        var picking by remember { mutableStateOf(false) }
        var discarding by remember { mutableStateOf(false) }
        val today = organizerController.organizerState.today
        val agendaText = AgendaText(LocalResources.current, today)
        val leave = { if (date == calculated) onClose() else discarding = true }
        bottomSheet.Content(leave) {
            organizerParts.SheetTitle(agendaTask.title)
            Column {
                val time = if (date == calculated) agendaTask.nextTime else agendaTask.due?.time
                val shown = agendaText.capital(agendaText.dayWithTime(date, time))
                organizerParts.DateBlock(stringResource(R.string.organizer_next_due), shown)
                agendaTask.recurrence?.let { recurrence ->
                    organizerParts.Label(agendaText.capital(agendaText.recurrence(agendaTask, recurrence)))
                }
            }
            NextButtons(agendaTask, date, onClose, { picking = true }, leave)
        }
        if (picking) {
            monthPicker.Content(date, today, { picking = false }) { picked ->
                date = picked
                picking = false
            }
        }
        if (discarding) {
            organizerParts.DiscardQuestion({ discarding = false }, onClose)
        }
    }

    @Composable
    private fun NextButtons(
        agendaTask: AgendaTask,
        date: LocalDate,
        onClose: () -> Unit,
        onPick: () -> Unit,
        onLeave: () -> Unit,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            homeAppParts.PrimaryButton(stringResource(R.string.ok)) {
                organizerController.finishUntil(agendaTask, date)
                onClose()
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(modifier = Modifier.weight(1f)) {
                    homeAppParts.SecondaryButton(stringResource(R.string.organizer_other_date), onPick)
                }
                Box(modifier = Modifier.weight(1f)) {
                    homeAppParts.SecondaryButton(stringResource(R.string.organizer_tba)) {
                        organizerController.finishWithoutDate(agendaTask)
                        onClose()
                    }
                }
            }
            homeAppParts.SecondaryButton(stringResource(R.string.cancel), onLeave)
        }
    }
}
