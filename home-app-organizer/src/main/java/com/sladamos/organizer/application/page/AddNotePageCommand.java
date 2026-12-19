package com.sladamos.organizer.application.page;

import com.sladamos.organizer.domain.page.NotePageId;
import com.sladamos.organizer.domain.page.NotePageTitle;
import java.util.Optional;

public record AddNotePageCommand(NotePageId id, Optional<NotePageId> parentId, NotePageTitle title) {}
