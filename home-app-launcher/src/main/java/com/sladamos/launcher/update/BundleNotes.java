package com.sladamos.launcher.update;

import java.util.List;
import java.util.stream.Stream;

public class BundleNotes {

    public List<String> notesOf(List<FreshUpdate> parts) {
        if (parts.size() == 1) {
            return parts.getFirst().notes();
        }
        return parts.stream().flatMap(this::namedNotes).toList();
    }

    private Stream<String> namedNotes(FreshUpdate part) {
        return part.notes().stream().map(note -> part.name() + ": " + note);
    }
}
