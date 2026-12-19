package com.sladamos.organizer.domain.page;

import java.util.Optional;

public record NotePagePlace(Optional<NotePageId> parentId, long position) {}
