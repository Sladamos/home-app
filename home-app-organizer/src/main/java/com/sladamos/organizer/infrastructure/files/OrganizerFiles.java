package com.sladamos.organizer.infrastructure.files;

import java.util.Optional;

public interface OrganizerFiles {

    void write(OrganizerFile file, byte[] content);

    Optional<byte[]> read(OrganizerFile file);

    void delete(OrganizerFile file);
}
