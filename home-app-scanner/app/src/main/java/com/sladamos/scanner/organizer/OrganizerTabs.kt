package com.sladamos.scanner.organizer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.sladamos.scanner.HomeAppColors

class OrganizerTabs(private val homeAppColors: HomeAppColors) {

    private val barShape = RoundedCornerShape(16.dp)
    private val tabShape = RoundedCornerShape(12.dp)

    @Composable
    fun Content(openedTab: OrganizerTab, onOpen: (OrganizerTab) -> Unit) {
        Row(
            modifier = Modifier.fillMaxWidth().background(homeAppColors.surface, barShape).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            OrganizerTab.entries.forEach { organizerTab ->
                val opened = organizerTab == openedTab
                Box(
                    modifier = Modifier.weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(tabShape)
                        .background(if (opened) homeAppColors.raisedSurface else Color.Transparent)
                        .selectable(selected = opened, role = Role.Tab) { onOpen(organizerTab) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        stringResource(organizerTab.label),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (opened) homeAppColors.text else homeAppColors.muted,
                    )
                }
            }
        }
    }
}
