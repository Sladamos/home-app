package com.sladamos.organizer.infrastructure.backup;

import com.sladamos.organizer.application.backup.BackedUpManual;
import com.sladamos.organizer.application.backup.BackedUpPhoto;
import com.sladamos.organizer.application.backup.EquipmentFiles;
import com.sladamos.organizer.domain.equipment.Equipment;
import com.sladamos.organizer.domain.equipment.EquipmentPhotoId;
import com.sladamos.organizer.domain.equipment.ManualContent;
import com.sladamos.organizer.domain.equipment.ManualFile;
import com.sladamos.organizer.domain.equipment.ManualName;
import com.sladamos.organizer.domain.equipment.ManualOrigin;
import com.sladamos.organizer.domain.equipment.PhotoContent;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class ZippedEquipmentFiles {

    private static final String PHOTOS = "equipment/";
    private static final String MANUALS = "manuals/";
    private static final String ADDED = "/added.pdf";
    private static final String ADDED_NAME = "/added.txt";
    private static final String DOWNLOADED = "/downloaded.pdf";

    public Map<String, byte[]> entriesOf(EquipmentFiles files) {
        Map<String, byte[]> entries = new LinkedHashMap<>();
        files.photos()
                .forEach(
                        photo -> entries.put(nameOf(photo.id()), photo.content().bytes()));
        files.manuals().forEach(manual -> putManual(entries, manual));
        return entries;
    }

    public EquipmentFiles filesFrom(Map<String, byte[]> entries, List<Equipment> equipment) {
        List<BackedUpPhoto> photos = equipment.stream()
                .map(Equipment::photoId)
                .flatMap(Optional::stream)
                .filter(id -> entries.containsKey(nameOf(id)))
                .map(id -> new BackedUpPhoto(id, new PhotoContent(entries.get(nameOf(id)))))
                .toList();
        List<BackedUpManual> manuals = equipment.stream()
                .map(owner -> manualOf(owner, entries))
                .flatMap(Optional::stream)
                .toList();
        return new EquipmentFiles(photos, manuals);
    }

    private void putManual(Map<String, byte[]> entries, BackedUpManual manual) {
        ManualFile file = manual.file();
        String folder = folderOf(manual.equipment());
        if (file.origin() == ManualOrigin.DOWNLOADED) {
            entries.put(folder + DOWNLOADED, file.content().bytes());
            return;
        }
        entries.put(folder + ADDED_NAME, file.name().value().getBytes(StandardCharsets.UTF_8));
        entries.put(folder + ADDED, file.content().bytes());
    }

    private Optional<BackedUpManual> manualOf(Equipment owner, Map<String, byte[]> entries) {
        String folder = folderOf(owner);
        Optional<ManualFile> added = Optional.ofNullable(entries.get(folder + ADDED))
                .map(content -> new ManualFile(
                        addedName(entries.get(folder + ADDED_NAME)), ManualOrigin.ADDED, new ManualContent(content)));
        Optional<ManualFile> downloaded = owner.manualLink()
                .filter(link -> entries.containsKey(folder + DOWNLOADED))
                .map(link -> new ManualFile(
                        link.fileName(), ManualOrigin.DOWNLOADED, new ManualContent(entries.get(folder + DOWNLOADED))));
        return added.or(() -> downloaded).map(file -> new BackedUpManual(owner, file));
    }

    private ManualName addedName(byte[] name) {
        return new ManualName(name == null ? "" : new String(name, StandardCharsets.UTF_8));
    }

    private String nameOf(EquipmentPhotoId id) {
        return PHOTOS + id.value() + ".jpg";
    }

    private String folderOf(Equipment equipment) {
        return MANUALS + equipment.id().value();
    }
}
