package com.sladamos.flat.application.flat;

import com.sladamos.flat.domain.flat.FlatId;
import com.sladamos.flat.domain.flat.FlatNotes;
import com.sladamos.flat.domain.flat.FlatStatus;
import java.util.Optional;

public record ChangeFlatCommand(FlatId id, Optional<FlatStatus> status, Optional<FlatNotes> notes) {}
