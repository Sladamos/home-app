package com.sladamos.organizer.infrastructure;

import com.sladamos.organizer.application.note.OrganizerStickyNoteTrashService;
import com.sladamos.organizer.application.page.OrganizerNoteDrawingService;
import com.sladamos.organizer.application.page.OrganizerNotePageTrashService;
import com.sladamos.organizer.application.page.OrganizerNotePictureService;
import com.sladamos.organizer.domain.exception.OrganizerStorageException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class OrganizerNoteMaintenance {

    private static final Logger log = LoggerFactory.getLogger(OrganizerNoteMaintenance.class);

    private final OrganizerStickyNoteTrashService organizerStickyNoteTrashService;
    private final OrganizerNotePageTrashService organizerNotePageTrashService;
    private final OrganizerNotePictureService organizerNotePictureService;
    private final OrganizerNoteDrawingService organizerNoteDrawingService;

    public OrganizerNoteMaintenance(
            OrganizerStickyNoteTrashService organizerStickyNoteTrashService,
            OrganizerNotePageTrashService organizerNotePageTrashService,
            OrganizerNotePictureService organizerNotePictureService,
            OrganizerNoteDrawingService organizerNoteDrawingService) {
        this.organizerStickyNoteTrashService = organizerStickyNoteTrashService;
        this.organizerNotePageTrashService = organizerNotePageTrashService;
        this.organizerNotePictureService = organizerNotePictureService;
        this.organizerNoteDrawingService = organizerNoteDrawingService;
    }

    public void purge() {
        organizerStickyNoteTrashService.purgeExpired();
        organizerNotePageTrashService.purgeExpired();
        purgePictures();
        purgeDrawings();
    }

    private void purgeDrawings() {
        try {
            organizerNoteDrawingService.purgeUnused();
        } catch (OrganizerStorageException exception) {
            log.warn("Drawings no note uses any more wait until their storage answers", exception);
        }
    }

    private void purgePictures() {
        try {
            organizerNotePictureService.purgeUnused();
        } catch (OrganizerStorageException exception) {
            log.warn("Pictures no note uses any more wait until their storage answers", exception);
        }
    }
}
