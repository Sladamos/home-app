package com.sladamos.organizer.domain.equipment;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.util.Arrays;

public class PhotoContent {

    public static final int MAX_BYTES = 20 * 1024 * 1024;

    private static final byte[] JPEG_START = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};

    private final byte[] bytes;

    public PhotoContent(byte[] bytes) {
        boolean photo = bytes != null
                && bytes.length > JPEG_START.length
                && Arrays.equals(bytes, 0, JPEG_START.length, JPEG_START, 0, JPEG_START.length);
        if (!photo) {
            throw new InvalidOrganizerValueException("organizer.validation.equipmentPhoto");
        }
        if (bytes.length > MAX_BYTES) {
            throw new InvalidOrganizerValueException("organizer.validation.photoSize");
        }
        this.bytes = bytes;
    }

    public byte[] bytes() {
        return bytes;
    }
}
