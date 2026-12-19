package com.sladamos.organizer.application.backup;

import com.sladamos.organizer.domain.equipment.PhotoContent;
import com.sladamos.organizer.domain.page.NotePicture;
import com.sladamos.organizer.domain.page.NotePictureId;
import com.sladamos.organizer.domain.page.NotePictureStorage;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class NotePictureFilesService {

    private static final Logger log = LoggerFactory.getLogger(NotePictureFilesService.class);

    private final NotePictureStorage notePictureStorage;

    public NotePictureFilesService(NotePictureStorage notePictureStorage) {
        this.notePictureStorage = notePictureStorage;
    }

    public List<BackedUpNotePicture> filesOf(List<NotePicture> pictures) {
        return pictures.stream()
                .map(NotePicture::id)
                .map(this::backedUp)
                .flatMap(Optional::stream)
                .toList();
    }

    public void store(List<BackedUpNotePicture> pictures) {
        pictures.forEach(picture -> notePictureStorage.store(picture.id(), picture.content()));
    }

    private Optional<BackedUpNotePicture> backedUp(NotePictureId id) {
        Optional<byte[]> stored = notePictureStorage.load(id);
        if (stored.isEmpty()) {
            log.warn("The picture {} is missing, so the backup goes without it", id.value());
        }
        return stored.map(PhotoContent::new).map(content -> new BackedUpNotePicture(id, content));
    }
}
