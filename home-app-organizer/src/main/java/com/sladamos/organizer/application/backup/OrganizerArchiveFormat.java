package com.sladamos.organizer.application.backup;

public interface OrganizerArchiveFormat {

    byte[] write(OrganizerArchive archive);

    OrganizerArchive read(byte[] file);
}
