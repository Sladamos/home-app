package com.sladamos.organizer.application.backup;

import com.sladamos.organizer.domain.equipment.EquipmentPhotoId;
import com.sladamos.organizer.domain.equipment.PhotoContent;

public record BackedUpPhoto(EquipmentPhotoId id, PhotoContent content) {}
