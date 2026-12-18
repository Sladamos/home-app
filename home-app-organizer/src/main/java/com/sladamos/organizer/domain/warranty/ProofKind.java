package com.sladamos.organizer.domain.warranty;

import java.util.Arrays;

public enum ProofKind {
    JPEG(new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF}),
    PDF(new byte[] {'%', 'P', 'D', 'F', '-'});

    private final byte[] firstBytes;

    ProofKind(byte[] firstBytes) {
        this.firstBytes = firstBytes;
    }

    public boolean begins(byte[] content) {
        return content.length > firstBytes.length
                && Arrays.equals(content, 0, firstBytes.length, firstBytes, 0, firstBytes.length);
    }
}
