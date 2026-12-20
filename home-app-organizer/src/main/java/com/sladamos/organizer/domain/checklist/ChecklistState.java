package com.sladamos.organizer.domain.checklist;

import java.time.LocalDate;
import java.util.Optional;

public record ChecklistState(Optional<LocalDate> archivedOn, Optional<LocalDate> trashedOn) {}
