package com.sladamos.scanner.organizer.note

import androidx.compose.ui.graphics.Color
import com.sladamos.scanner.R

enum class NoteColour(val paper: Color, val label: Int) {
    YELLOW(Color(0xFFF7DF7E), R.string.note_yellow),
    ORANGE(Color(0xFFF6BD88), R.string.note_orange),
    PINK(Color(0xFFF2AFC3), R.string.note_pink),
    VIOLET(Color(0xFFCDB8F3), R.string.note_violet),
    BLUE(Color(0xFFA6CFF0), R.string.note_blue),
    GREEN(Color(0xFFB2DBA4), R.string.note_green),
}
