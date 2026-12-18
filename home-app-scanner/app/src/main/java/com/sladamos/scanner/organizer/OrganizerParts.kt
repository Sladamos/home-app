package com.sladamos.scanner.organizer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.sladamos.scanner.HomeAppLook
import com.sladamos.scanner.R

class OrganizerParts(private val homeAppLook: HomeAppLook) {

    private val chipShape = RoundedCornerShape(12.dp)
    private val homeAppColors = homeAppLook.homeAppColors

    @Composable
    fun SheetTitle(text: String) {
        Text(
            text,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = homeAppColors.text,
        )
    }

    @Composable
    fun Label(text: String) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = homeAppColors.muted)
    }

    @Composable
    fun DateBlock(label: String, date: String) {
        Column {
            Label(label)
            Text(
                date,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = homeAppColors.text,
            )
        }
    }

    @Composable
    fun Chip(text: String, modifier: Modifier, onClick: () -> Unit) {
        Box(
            modifier = modifier.heightIn(min = 48.dp)
                .clip(chipShape)
                .border(1.dp, homeAppColors.line, chipShape)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text, style = MaterialTheme.typography.titleSmall, color = homeAppColors.text)
        }
    }

    @Composable
    fun ChoiceChip(text: String, selected: Boolean, onClick: () -> Unit) {
        Box(
            modifier = Modifier.heightIn(min = 48.dp)
                .clip(chipShape)
                .background(if (selected) homeAppColors.accent.copy(alpha = 0.15f) else homeAppColors.surface)
                .border(1.dp, if (selected) homeAppColors.accent else homeAppColors.line, chipShape)
                .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text,
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) homeAppColors.accent else homeAppColors.text,
            )
        }
    }

    @Composable
    fun DiscardQuestion(onStay: () -> Unit, onDiscard: () -> Unit) {
        Dialog(onDismissRequest = onStay) {
            Surface(shape = RoundedCornerShape(28.dp), color = homeAppColors.raisedSurface) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SheetTitle(stringResource(R.string.organizer_discard_title))
                    homeAppLook.homeAppParts.PrimaryButton(stringResource(R.string.organizer_discard_back), onStay)
                    homeAppLook.homeAppParts.SecondaryButton(stringResource(R.string.organizer_discard), onDiscard)
                }
            }
        }
    }
}
