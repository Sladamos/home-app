package com.sladamos.organizer.application.page;

import com.sladamos.organizer.domain.page.NotePageDocument;
import com.sladamos.organizer.domain.page.NotePageId;
import com.sladamos.organizer.domain.page.NotePageTitle;

public record WriteNotePageCommand(NotePageId id, NotePageTitle title, NotePageDocument document, long revision) {}
