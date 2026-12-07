package com.sladamos.launcher.update;

import java.net.URI;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ReleaseNotesSource {

    private static final Logger log = LoggerFactory.getLogger(ReleaseNotesSource.class);
    private static final ReleaseNotes NO_NOTES = new ReleaseNotes(List.of());

    private final SmallDownload smallDownload;
    private final ReleaseNotesReader releaseNotesReader = new ReleaseNotesReader();

    public ReleaseNotesSource(SmallDownload smallDownload) {
        this.smallDownload = smallDownload;
    }

    public ReleaseNotes notesAt(Optional<URI> address) {
        if (address.isEmpty()) {
            return NO_NOTES;
        }
        try {
            byte[] content = smallDownload.fetch(address.get());
            return releaseNotesReader.read(content);
        } catch (UpdateFailedException exception) {
            log.info("Could not download what is new: {}", exception.getMessage());
            return NO_NOTES;
        }
    }
}
