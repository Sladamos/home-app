package com.sladamos.scanner.organizer.checklist

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sladamos.scanner.HomeAppLook
import com.sladamos.scanner.R
import com.sladamos.scanner.organizer.AgendaRows
import com.sladamos.scanner.organizer.WithoutContent

class ChecklistsBoard(
    private val checklistsController: ChecklistsController,
    private val homeAppLook: HomeAppLook,
) {

    private val rowShape = RoundedCornerShape(16.dp)
    private val lineShape = RoundedCornerShape(4.dp)
    private val homeAppColors = homeAppLook.homeAppColors
    private val agendaRows = AgendaRows(homeAppLook)
    private val withoutContent = WithoutContent(homeAppLook)

    @Composable
    fun Content(modifier: Modifier, onOpen: (String) -> Unit) {
        val checklistsState = checklistsController.checklistsState
        val notice = checklistsState.notice
        Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            notice?.let { text -> withoutContent.Warning(stringResource(text)) }
            if (checklistsState.checklists.isNotEmpty()) {
                Checklists(checklistsState.checklists, onOpen)
            } else if (notice == null) {
                withoutContent.Content(checklistsState.agendaView, R.string.checklist_none) {
                    checklistsController.readAgain()
                }
            }
        }
    }

    @Composable
    private fun Checklists(checklists: List<Checklist>, onOpen: (String) -> Unit) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ChecklistKind.entries.forEach { checklistKind ->
                val shown = checklists.filter { checklist -> checklist.kind == checklistKind }
                if (shown.isNotEmpty()) {
                    item { agendaRows.Heading(stringResource(checklistKind.label), homeAppColors.muted, null) }
                    items(shown) { checklist -> ChecklistRow(checklist) { onOpen(checklist.id) } }
                }
            }
        }
    }

    @Composable
    private fun ChecklistRow(checklist: Checklist, onOpen: () -> Unit) {
        Column(
            modifier = Modifier.fillMaxWidth()
                .heightIn(min = 64.dp)
                .clip(rowShape)
                .background(homeAppColors.surface)
                .clickable(role = Role.Button, onClick = onOpen)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    checklist.name,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = homeAppColors.text,
                )
                if (checklist.items.isNotEmpty()) {
                    Text(
                        countOf(checklist),
                        style = MaterialTheme.typography.bodyMedium,
                        color = homeAppColors.muted,
                    )
                }
            }
            if (checklist.items.isNotEmpty()) {
                Progress(checklist)
            }
        }
    }

    @Composable
    private fun Progress(checklist: Checklist) {
        val share = checklist.checkedItems().size.toFloat() / checklist.items.size
        Box(modifier = Modifier.fillMaxWidth().clip(lineShape).background(homeAppColors.raisedSurface).height(4.dp)) {
            val done = Modifier.fillMaxWidth(share).height(4.dp).clip(lineShape)
            if (checklist.finished()) {
                Box(modifier = done.background(homeAppColors.success))
            } else {
                Box(modifier = done.background(homeAppColors.organizer))
            }
        }
    }

    @Composable
    private fun countOf(checklist: Checklist): String {
        return stringResource(R.string.checklist_count, checklist.checkedItems().size, checklist.items.size)
    }
}
