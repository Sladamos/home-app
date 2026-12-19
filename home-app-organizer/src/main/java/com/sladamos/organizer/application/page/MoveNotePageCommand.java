package com.sladamos.organizer.application.page;

import com.sladamos.organizer.domain.page.NotePageId;
import java.util.Optional;

public record MoveNotePageCommand(NotePageId id, Optional<NotePageId> parentId, Optional<NotePageId> beforeId) {}
