package com.sladamos.scanner.organizer.checklist

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.sladamos.scanner.HomeAppColors
import com.sladamos.scanner.R

class ChecklistRows(private val homeAppColors: HomeAppColors) {

    private val rowShape = RoundedCornerShape(14.dp)
    private val boxShape = RoundedCornerShape(8.dp)

    @Composable
    fun Item(checklistItem: ChecklistItem, waits: Boolean, onTick: () -> Unit) {
        val checked = checklistItem.checked
        Row(
            modifier = Modifier.fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(rowShape)
                .background(if (checked) Color.Transparent else homeAppColors.surface)
                .toggleable(value = checked, role = Role.Checkbox) { onTick() }
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            TickBox(checked)
            Text(
                checklistItem.text,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                textDecoration = if (checked) TextDecoration.LineThrough else null,
                color = if (checked) homeAppColors.muted else homeAppColors.text,
            )
            if (waits) {
                Text(
                    stringResource(R.string.note_waits),
                    style = MaterialTheme.typography.labelMedium,
                    color = homeAppColors.warning,
                )
            }
        }
    }

    @Composable
    private fun TickBox(checked: Boolean) {
        val box = Modifier.size(26.dp).clip(boxShape)
        if (!checked) {
            Box(modifier = box.border(2.dp, homeAppColors.muted, boxShape))
            return
        }
        Box(modifier = box.background(homeAppColors.success), contentAlignment = Alignment.Center) {
            Icon(
                painterResource(R.drawable.ic_check),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = homeAppColors.background,
            )
        }
    }
}
