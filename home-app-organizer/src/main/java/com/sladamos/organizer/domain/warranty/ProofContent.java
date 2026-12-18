package com.sladamos.organizer.domain.warranty;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.util.Arrays;

public class ProofContent {

    public static final int MAX_BYTES = 20 * 1024 * 1024;

    private final byte[] bytes;
    private final ProofKind kind;

    public ProofContent(byte[] bytes) {
        if (bytes == null) {
            throw new InvalidOrganizerValueException("organizer.validation.proofKind");
        }
        if (bytes.length > MAX_BYTES) {
            throw new InvalidOrganizerValueException("organizer.validation.proofSize");
        }
        this.bytes = bytes;
        this.kind = Arrays.stream(ProofKind.values())
                .filter(candidate -> candidate.begins(bytes))
                .findFirst()
                .orElseThrow(() -> new InvalidOrganizerValueException("organizer.validation.proofKind"));
    }

    public byte[] bytes() {
        return bytes;
    }

    public ProofKind kind() {
        return kind;
    }
}
