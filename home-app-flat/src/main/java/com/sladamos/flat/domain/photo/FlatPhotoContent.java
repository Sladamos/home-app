package com.sladamos.flat.domain.photo;

import com.sladamos.flat.domain.exception.FlatRuleViolationException;

public record FlatPhotoContent(FlatPhotoKind kind, byte[] bytes) {

    public static final int LARGEST = 3_000_000;

    public FlatPhotoContent {
        if (bytes.length > LARGEST) {
            throw new FlatRuleViolationException("flat.photo.size");
        }
    }

    public FlatPhotoContent(byte[] bytes) {
        this(FlatPhotoKind.of(bytes), bytes);
    }
}
