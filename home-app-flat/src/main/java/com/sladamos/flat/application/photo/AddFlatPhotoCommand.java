package com.sladamos.flat.application.photo;

import com.sladamos.flat.domain.photo.FlatPhoto;
import com.sladamos.flat.domain.photo.FlatPhotoContent;

public record AddFlatPhotoCommand(FlatPhoto photo, FlatPhotoContent content) {}
