package com.sladamos.organizer.infrastructure.files;

import com.sladamos.organizer.domain.equipment.EquipmentPhotoId;
import com.sladamos.organizer.domain.equipment.EquipmentPhotoStorage;
import com.sladamos.organizer.domain.equipment.PhotoContent;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class StoredEquipmentPhotos implements EquipmentPhotoStorage {

    private static final String FOLDER = "equipment/";

    private final OrganizerFiles organizerFiles;

    public StoredEquipmentPhotos(OrganizerFiles organizerFiles) {
        this.organizerFiles = organizerFiles;
    }

    @Override
    public void store(EquipmentPhotoId id, PhotoContent content) {
        OrganizerFile file = fileOf(id);
        organizerFiles.write(file, content.bytes());
    }

    @Override
    public Optional<byte[]> load(EquipmentPhotoId id) {
        OrganizerFile file = fileOf(id);
        return organizerFiles.read(file);
    }

    @Override
    public void remove(EquipmentPhotoId id) {
        OrganizerFile file = fileOf(id);
        organizerFiles.delete(file);
    }

    private OrganizerFile fileOf(EquipmentPhotoId id) {
        return new OrganizerFile(FOLDER + id.value() + ".jpg", "image/jpeg");
    }
}
