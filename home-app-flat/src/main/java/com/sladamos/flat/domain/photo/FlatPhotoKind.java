package com.sladamos.flat.domain.photo;

import com.sladamos.flat.domain.exception.FlatRuleViolationException;
import java.util.Arrays;

public enum FlatPhotoKind {
    JPEG("image/jpeg", new int[] {0xFF, 0xD8, 0xFF}),
    PNG("image/png", new int[] {0x89, 'P', 'N', 'G'});

    private final String mediaType;

    private final int[] beginning;

    FlatPhotoKind(String mediaType, int[] beginning) {
        this.mediaType = mediaType;
        this.beginning = beginning;
    }

    public static FlatPhotoKind of(byte[] content) {
        return Arrays.stream(values())
                .filter(kind -> kind.begins(content))
                .findFirst()
                .orElseThrow(() -> new FlatRuleViolationException("flat.photo.kind"));
    }

    public String mediaType() {
        return mediaType;
    }

    private boolean begins(byte[] content) {
        if (content.length < beginning.length) {
            return false;
        }
        for (int index = 0; index < beginning.length; index++) {
            if (Byte.toUnsignedInt(content[index]) != beginning[index]) {
                return false;
            }
        }
        return true;
    }
}
