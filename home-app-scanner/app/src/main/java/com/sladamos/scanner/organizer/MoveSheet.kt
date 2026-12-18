package com.sladamos.scanner.organizer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.sladamos.scanner.HomeAppLook
import com.sladamos.scanner.R

class MoveSheet(private val organizerController: OrganizerController, private val homeAppLook: HomeAppLook) {

    private val homeAppColors = homeAppLook.homeAppColors
    private val homeAppParts = homeAppLook.homeAppParts
    private val organizerParts = OrganizerParts(homeAppLook)
    private val bottomSheet = BottomSheet(homeAppColors)
    private val monthPicker = MonthPicker(homeAppLook)
    private val shiftRow = ShiftRow(organizerParts, homeAppColors)
    private val optionShape = RoundedCornerShape(14.dp)

    @Composable
    fun Content(agendaTask: AgendaTask, onClose: () -> Unit) {
        val from = agendaTask.due?.date
        var moveDraft by remember(agendaTask) { mutableStateOf(MoveDraft(from, from, false)) }
        var picking by remember { mutableStateOf(false) }
        var discarding by remember { mutableStateOf(false) }
        val leave = { if (moveDraft.changed) discarding = true else onClose() }
        bottomSheet.Content(leave) {
            organizerParts.SheetTitle(agendaTask.title)
            ChosenDate(moveDraft)
            if (moveDraft.date != null) {
                QuickShifts { count, unit -> moveDraft = moveDraft.shift(count, unit) }
                shiftRow.Content { count, unit -> moveDraft = moveDraft.shift(count, unit) }
            }
            homeAppParts.SecondaryButton(stringResource(R.string.organizer_pick_day)) { picking = true }
            if (from != null && agendaTask.recurrence?.kind == RecurrenceKind.FIXED) {
                Scope(moveDraft.wholeSchedule) { whole -> moveDraft = moveDraft.copy(wholeSchedule = whole) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(modifier = Modifier.weight(1f)) {
                    homeAppParts.SecondaryButton(stringResource(R.string.cancel), leave)
                }
                Box(modifier = Modifier.weight(1f)) {
                    homeAppParts.PrimaryButton(stringResource(R.string.save)) {
                        save(agendaTask, moveDraft)
                        onClose()
                    }
                }
            }
        }
        if (picking) {
            val today = organizerController.organizerState.today
            monthPicker.Content(moveDraft.date, today, { picking = false }) { picked ->
                moveDraft = moveDraft.copy(date = picked)
                picking = false
            }
        }
        if (discarding) {
            organizerParts.DiscardQuestion({ discarding = false }, onClose)
        }
    }

    private fun save(agendaTask: AgendaTask, moveDraft: MoveDraft) {
        moveDraft.newDate?.let { newDate ->
            organizerController.move(agendaTask, newDate, moveDraft.wholeSchedule)
        }
    }

    @Composable
    private fun ChosenDate(moveDraft: MoveDraft) {
        val agendaText = AgendaText(LocalResources.current, organizerController.organizerState.today)
        val label = if (moveDraft.newDate == null) R.string.organizer_due else R.string.organizer_new_due
        val undated = stringResource(R.string.organizer_undated)
        val shown = moveDraft.date?.let { date -> agendaText.capital(agendaText.fullDay(date)) } ?: undated
        organizerParts.DateBlock(stringResource(label), shown)
    }

    @Composable
    private fun QuickShifts(onShift: (Long, PeriodUnit) -> Unit) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val half = Modifier.weight(1f)
                val back = stringResource(R.string.organizer_day_back)
                val forward = stringResource(R.string.organizer_day_forward)
                organizerParts.Chip(back, half) { onShift(-1, PeriodUnit.DAY) }
                organizerParts.Chip(forward, half) { onShift(1, PeriodUnit.DAY) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val half = Modifier.weight(1f)
                val week = stringResource(R.string.organizer_week_forward)
                val month = stringResource(R.string.organizer_month_forward)
                organizerParts.Chip(week, half) { onShift(1, PeriodUnit.WEEK) }
                organizerParts.Chip(month, half) { onShift(1, PeriodUnit.MONTH) }
            }
        }
    }

    @Composable
    private fun Scope(wholeSchedule: Boolean, onChange: (Boolean) -> Unit) {
        Column(modifier = Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ScopeOption(R.string.organizer_only_once, !wholeSchedule) { onChange(false) }
            ScopeOption(R.string.organizer_whole_schedule, wholeSchedule) { onChange(true) }
        }
    }

    @Composable
    private fun ScopeOption(label: Int, selected: Boolean, onSelect: () -> Unit) {
        Row(
            modifier = Modifier.fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(optionShape)
                .background(homeAppColors.raisedSurface)
                .border(1.dp, if (selected) homeAppColors.accent else homeAppColors.line, optionShape)
                .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val colors = RadioButtonDefaults.colors(homeAppColors.accent, homeAppColors.muted)
            RadioButton(selected = selected, onClick = null, colors = colors)
            Text(stringResource(label), style = MaterialTheme.typography.bodyLarge, color = homeAppColors.text)
        }
    }
}
