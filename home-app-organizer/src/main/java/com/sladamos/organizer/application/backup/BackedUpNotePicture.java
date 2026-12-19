package com.sladamos.organizer.application.backup;

import com.sladamos.organizer.domain.equipment.PhotoContent;
import com.sladamos.organizer.domain.page.NotePictureId;

public record BackedUpNotePicture(NotePictureId id, PhotoContent content) {}
