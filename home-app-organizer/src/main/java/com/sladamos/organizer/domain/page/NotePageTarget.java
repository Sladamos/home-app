package com.sladamos.organizer.domain.page;

import java.util.Optional;

public record NotePageTarget(Optional<NotePageId> parentId, Optional<NotePageId> beforeId) {}
