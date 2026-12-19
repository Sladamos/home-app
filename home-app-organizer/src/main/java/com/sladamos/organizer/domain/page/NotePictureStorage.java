package com.sladamos.organizer.domain.page;

import com.sladamos.organizer.domain.equipment.PhotoContent;
import java.util.Optional;

public interface NotePictureStorage {

    void store(NotePictureId id, PhotoContent content);

    Optional<byte[]> load(NotePictureId id);

    void remove(NotePictureId id);
}
