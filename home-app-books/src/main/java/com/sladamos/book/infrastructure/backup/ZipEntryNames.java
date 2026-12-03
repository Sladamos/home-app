package com.sladamos.book.infrastructure.backup;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.springframework.stereotype.Component;

@Component
public class ZipEntryNames {

    private static final byte[] ZIP_START = {'P', 'K', 3, 4};

    public boolean containsEntry(byte[] file, String name) {
        return looksLikeZip(file) && indexOf(file, name.getBytes(StandardCharsets.UTF_8)) >= 0;
    }

    public boolean looksLikeZip(byte[] file) {
        return file.length >= ZIP_START.length
                && Arrays.equals(file, 0, ZIP_START.length, ZIP_START, 0, ZIP_START.length);
    }

    private int indexOf(byte[] file, byte[] name) {
        for (int start = 0; start <= file.length - name.length; start++) {
            if (Arrays.equals(file, start, start + name.length, name, 0, name.length)) {
                return start;
            }
        }
        return -1;
    }
}
