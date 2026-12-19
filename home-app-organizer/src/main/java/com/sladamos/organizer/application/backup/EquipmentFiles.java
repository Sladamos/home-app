package com.sladamos.organizer.application.backup;

import java.util.List;

public record EquipmentFiles(List<BackedUpPhoto> photos, List<BackedUpManual> manuals) {

    public EquipmentFiles {
        photos = List.copyOf(photos);
        manuals = List.copyOf(manuals);
    }
}
