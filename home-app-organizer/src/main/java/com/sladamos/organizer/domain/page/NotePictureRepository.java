package com.sladamos.organizer.domain.page;

import java.time.LocalDate;
import java.util.List;

public interface NotePictureRepository {

    List<NotePicture> all();

    boolean contains(NotePictureId id);

    List<NotePicture> unusedAddedBefore(LocalDate day);

    void save(NotePicture picture);

    void remove(NotePictureId id);
}
