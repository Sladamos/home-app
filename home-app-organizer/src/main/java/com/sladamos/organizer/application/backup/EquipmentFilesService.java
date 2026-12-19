package com.sladamos.organizer.application.backup;

import com.sladamos.organizer.domain.equipment.Equipment;
import com.sladamos.organizer.domain.equipment.EquipmentPhotoId;
import com.sladamos.organizer.domain.equipment.EquipmentPhotoStorage;
import com.sladamos.organizer.domain.equipment.ManualFile;
import com.sladamos.organizer.domain.equipment.ManualStorage;
import com.sladamos.organizer.domain.equipment.PhotoContent;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class EquipmentFilesService {

    private static final Logger log = LoggerFactory.getLogger(EquipmentFilesService.class);

    private final EquipmentPhotoStorage equipmentPhotoStorage;
    private final ManualStorage manualStorage;

    public EquipmentFilesService(EquipmentPhotoStorage equipmentPhotoStorage, ManualStorage manualStorage) {
        this.equipmentPhotoStorage = equipmentPhotoStorage;
        this.manualStorage = manualStorage;
    }

    public EquipmentFiles filesOf(List<Equipment> equipment) {
        List<BackedUpPhoto> photos = equipment.stream()
                .map(Equipment::photoId)
                .flatMap(Optional::stream)
                .map(this::backedUp)
                .flatMap(Optional::stream)
                .toList();
        List<BackedUpManual> manuals =
                equipment.stream().map(this::manualOf).flatMap(Optional::stream).toList();
        return new EquipmentFiles(photos, manuals);
    }

    public void store(EquipmentFiles files) {
        files.photos().forEach(photo -> equipmentPhotoStorage.store(photo.id(), photo.content()));
        files.manuals().forEach(manual -> manualStorage.store(manual.equipment(), manual.file()));
    }

    private Optional<BackedUpPhoto> backedUp(EquipmentPhotoId id) {
        Optional<byte[]> stored = equipmentPhotoStorage.load(id);
        if (stored.isEmpty()) {
            log.warn("The photo {} is missing, so the backup goes without it", id.value());
        }
        return stored.map(PhotoContent::new).map(content -> new BackedUpPhoto(id, content));
    }

    private Optional<BackedUpManual> manualOf(Equipment equipment) {
        Optional<ManualFile> manual = manualStorage.load(equipment);
        return manual.map(file -> new BackedUpManual(equipment, file));
    }
}
