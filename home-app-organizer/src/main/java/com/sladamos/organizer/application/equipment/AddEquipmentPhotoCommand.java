package com.sladamos.organizer.application.equipment;

import com.sladamos.organizer.domain.equipment.EquipmentId;
import com.sladamos.organizer.domain.equipment.EquipmentPhotoId;
import com.sladamos.organizer.domain.equipment.PhotoContent;

public record AddEquipmentPhotoCommand(EquipmentId equipmentId, EquipmentPhotoId photoId, PhotoContent content) {}
