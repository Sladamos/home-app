package com.sladamos.flat.domain.flat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

public record FlatState(FlatStatus status, Optional<LocalDateTime> visitAt, Optional<LocalDate> trashedOn) {

    public FlatState withStatus(FlatStatus newStatus) {
        return new FlatState(newStatus, visitAt, trashedOn);
    }

    public FlatState withTrashedOn(Optional<LocalDate> newTrashedOn) {
        return new FlatState(status, visitAt, newTrashedOn);
    }
}
