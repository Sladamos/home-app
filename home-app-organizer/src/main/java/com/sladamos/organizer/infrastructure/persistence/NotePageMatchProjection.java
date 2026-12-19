package com.sladamos.organizer.infrastructure.persistence;

import java.util.UUID;

public interface NotePageMatchProjection {

    UUID getPageId();

    String getPlainText();
}
