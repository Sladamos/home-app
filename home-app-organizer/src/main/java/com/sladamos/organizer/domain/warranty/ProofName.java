package com.sladamos.organizer.domain.warranty;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;

public record ProofName(String value) {

    public static final int MAX_LENGTH = 255;

    public ProofName {
        value = value == null ? "" : value.strip();
        if (value.isEmpty() || value.length() > MAX_LENGTH) {
            throw new InvalidOrganizerValueException("organizer.validation.proofName");
        }
    }
}
