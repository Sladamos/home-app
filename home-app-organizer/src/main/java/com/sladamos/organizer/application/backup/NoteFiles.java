package com.sladamos.organizer.application.backup;

import java.util.List;

public record NoteFiles(List<BackedUpNotePicture> pictures, List<BackedUpNoteDrawing> drawings) {

    public NoteFiles {
        pictures = List.copyOf(pictures);
        drawings = List.copyOf(drawings);
    }
}
