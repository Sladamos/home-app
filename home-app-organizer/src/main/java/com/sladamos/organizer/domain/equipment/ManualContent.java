package com.sladamos.organizer.domain.equipment;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.nio.charset.StandardCharsets;

public class ManualContent {

    public static final int MAX_BYTES = 50 * 1024 * 1024;

    private static final int HEADER_WITHIN = 1024;
    private static final String PDF_HEADER = "%PDF-";

    private final byte[] bytes;

    public ManualContent(byte[] bytes) {
        if (bytes == null) {
            throw new InvalidOrganizerValueException("organizer.validation.manualKind");
        }
        if (bytes.length > MAX_BYTES) {
            throw new InvalidOrganizerValueException("organizer.validation.manualSize");
        }
        int headerLength = Math.min(bytes.length, HEADER_WITHIN);
        String header = new String(bytes, 0, headerLength, StandardCharsets.ISO_8859_1);
        if (!header.contains(PDF_HEADER)) {
            throw new InvalidOrganizerValueException("organizer.validation.manualKind");
        }
        this.bytes = bytes;
    }

    public byte[] bytes() {
        return bytes;
    }
}
