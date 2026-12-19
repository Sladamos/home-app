package com.sladamos.organizer.infrastructure.files;

import com.sladamos.organizer.domain.equipment.PhotoContent;
import com.sladamos.organizer.domain.page.NotePictureId;
import com.sladamos.organizer.domain.page.NotePictureStorage;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class StoredNotePictures implements NotePictureStorage {

    private static final String FOLDER = "note-pictures/";

    private final OrganizerFiles organizerFiles;

    public StoredNotePictures(OrganizerFiles organizerFiles) {
        this.organizerFiles = organizerFiles;
    }

    @Override
    public void store(NotePictureId id, PhotoContent content) {
        OrganizerFile file = fileOf(id);
        organizerFiles.write(file, content.bytes());
    }

    @Override
    public Optional<byte[]> load(NotePictureId id) {
        OrganizerFile file = fileOf(id);
        return organizerFiles.read(file);
    }

    @Override
    public void remove(NotePictureId id) {
        OrganizerFile file = fileOf(id);
        organizerFiles.delete(file);
    }

    private OrganizerFile fileOf(NotePictureId id) {
        return new OrganizerFile(FOLDER + id.value() + ".jpg", "image/jpeg");
    }
}
