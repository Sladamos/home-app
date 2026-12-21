package com.sladamos.flat.domain.photo;

import com.sladamos.flat.domain.flat.FlatId;
import java.util.List;
import java.util.Optional;

public interface FlatPhotoRepository {

    List<FlatPhoto> gallery();

    int galleryCount(FlatId flatId);

    Optional<FlatPhotoContent> contentOf(FlatPhotoId id);

    void add(FlatPhoto photo, FlatPhotoContent content);

    void remove(FlatPhotoId id);

    void removeFloorPlansOf(FlatId flatId);
}
