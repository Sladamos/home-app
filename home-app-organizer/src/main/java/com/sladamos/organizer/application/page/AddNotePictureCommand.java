package com.sladamos.organizer.application.page;

import com.sladamos.organizer.domain.equipment.PhotoContent;
import com.sladamos.organizer.domain.page.NotePictureId;

public record AddNotePictureCommand(NotePictureId id, PhotoContent content) {}
