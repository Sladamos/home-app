package com.sladamos.organizer.domain.page;

import java.time.LocalDate;
import java.util.Optional;

public record NotePageState(boolean pinned, Optional<LocalDate> trashedOn) {}
