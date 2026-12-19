package com.sladamos.scanner.organizer.note

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sladamos.scanner.HomeAppLook
import com.sladamos.scanner.R
import com.sladamos.scanner.organizer.BottomSheet
import com.sladamos.scanner.organizer.OrganizerParts

class NoteSheet(
    private val notesController: NotesController,
    private val notePaper: NotePaper,
    private val homeAppLook: HomeAppLook,
) {

    private val homeAppColors = homeAppLook.homeAppColors
    private val homeAppParts = homeAppLook.homeAppParts
    private val organizerParts = OrganizerParts(homeAppLook)
    private val bottomSheet = BottomSheet(homeAppColors)

    @Composable
    fun Content(noteDraft: NoteDraft) {
        var asking by remember { mutableStateOf(false) }
        val leave = { if (noteDraft.changed()) asking = true else notesController.close() }
        val opened = noteDraft.opened
        bottomSheet.Content(leave) {
            organizerParts.SheetTitle(stringResource(if (opened == null) R.string.note_new else R.string.note))
            Words(noteDraft)
            Colours(noteDraft)
            if (opened != null && !noteDraft.changed()) {
                homeAppParts.PrimaryButton(stringResource(R.string.note_settled)) { notesController.settle(opened) }
            } else {
                val text = if (opened == null) R.string.note_add else R.string.save
                homeAppParts.PrimaryButton(stringResource(text)) { notesController.save() }
            }
            homeAppParts.SecondaryButton(stringResource(R.string.cancel), leave)
        }
        if (asking) {
            organizerParts.DiscardQuestion({ asking = false }, { notesController.close() })
        }
    }

    @Composable
    private fun Words(noteDraft: NoteDraft) {
        val focusRequester = remember { FocusRequester() }
        val label = stringResource(R.string.note_text)
        val handwriting = TextStyle(
            color = notePaper.ink,
            fontFamily = notePaper.handwriting,
            fontSize = 22.sp,
            lineHeight = 28.sp,
        )
        LaunchedEffect(Unit) {
            if (noteDraft.opened == null) {
                focusRequester.requestFocus()
            }
        }
        BasicTextField(
            value = noteDraft.text,
            onValueChange = { text -> notesController.write(noteDraft.written(text)) },
            modifier = notePaper.sheet(Modifier.fillMaxWidth(), noteDraft.colour.paper)
                .heightIn(min = 180.dp)
                .padding(18.dp)
                .focusRequester(focusRequester)
                .semantics { contentDescription = label },
            textStyle = handwriting,
            cursorBrush = SolidColor(notePaper.ink),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            decorationBox = { field ->
                if (noteDraft.text.isEmpty()) {
                    Text(
                        stringResource(R.string.note_example),
                        style = handwriting,
                        color = notePaper.ink.copy(alpha = 0.7f),
                    )
                }
                field()
            },
        )
    }

    @Composable
    private fun Colours(noteDraft: NoteDraft) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            NoteColour.entries.forEach { noteColour -> Dot(noteDraft, noteColour) }
        }
    }

    @Composable
    private fun Dot(noteDraft: NoteDraft, noteColour: NoteColour) {
        val label = stringResource(noteColour.label)
        val chosen = noteColour == noteDraft.colour
        Box(
            modifier = Modifier.size(48.dp)
                .clip(CircleShape)
                .selectable(selected = chosen, role = Role.RadioButton) {
                    notesController.write(noteDraft.copy(colour = noteColour))
                }
                .semantics { contentDescription = label },
            contentAlignment = Alignment.Center,
        ) {
            val ring = if (chosen) Modifier.border(3.dp, homeAppColors.text, CircleShape) else Modifier
            Box(ring.size(40.dp).padding(6.dp).background(noteColour.paper, CircleShape))
        }
    }
}
