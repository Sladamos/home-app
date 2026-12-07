package com.sladamos.launcher.update;

import java.util.List;
import java.util.Locale;

public record ReleaseNotes(List<ReleaseNote> notes) {

    public List<String> in(Locale locale) {
        return notes.stream().map(note -> note.in(locale)).toList();
    }

    public boolean isEmpty() {
        return notes.isEmpty();
    }
}
