package com.sladamos.flat.domain.photo;

import com.sladamos.flat.domain.flat.FlatId;

public record FlatPhoto(FlatPhotoId id, FlatId flatId, FlatPhotoPurpose purpose) {}
