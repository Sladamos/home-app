package com.sladamos.organizer.infrastructure.backup;

import java.util.LinkedHashMap;
import com.sladamos.organizer.application.backup.BackedUpNotePicture;
import com.sladamos.organizer.application.backup.BackedUpProof;
import com.sladamos.organizer.application.backup.EquipmentFiles;
import com.sladamos.organizer.application.backup.OrganizerArchive;
import com.sladamos.organizer.application.backup.OrganizerArchiveFormat;
import com.sladamos.organizer.application.backup.OrganizerBackup;
import com.sladamos.organizer.application.backup.OrganizerBackupFormat;
import com.sladamos.organizer.domain.equipment.Equipment;
import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import com.sladamos.organizer.domain.exception.OrganizerRuleViolationException;
import com.sladamos.organizer.domain.page.NotePicture;
import com.sladamos.organizer.domain.warranty.ProofContent;
import com.sladamos.organizer.domain.warranty.WarrantyProof;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import org.springframework.stereotype.Component;

@Component
public class ZipOrganizerArchiveFormat implements OrganizerArchiveFormat {

    private static final String UNREADABLE = "organizer.backup.format";
    private static final String DOCUMENT = "contents.json";
    private static final String PROOFS = "proofs/";

    private final OrganizerBackupFormat organizerBackupFormat;
    private final ZippedEquipmentFiles zippedEquipmentFiles;
    private final ZippedNotePictures zippedNotePictures;

    public ZipOrganizerArchiveFormat(
            OrganizerBackupFormat organizerBackupFormat,
            ZippedEquipmentFiles zippedEquipmentFiles,
            ZippedNotePictures zippedNotePictures) {
        this.organizerBackupFormat = organizerBackupFormat;
        this.zippedEquipmentFiles = zippedEquipmentFiles;
        this.zippedNotePictures = zippedNotePictures;
    }

    @Override
    public byte[] write(OrganizerArchive archive) {
        Map<String, byte[]> entries = entriesOf(archive);
        ByteArrayOutputStream file = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(file)) {
            for (Map.Entry<String, byte[]> entry : entries.entrySet()) {
                zip.putNextEntry(new ZipEntry(entry.getKey()));
                zip.write(entry.getValue());
                zip.closeEntry();
            }
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
        return file.toByteArray();
    }

    @Override
    public OrganizerArchive read(byte[] file) {
        if (!isZip(file)) {
            OrganizerBackup withoutFiles = organizerBackupFormat.read(file);
            return new OrganizerArchive(withoutFiles, List.of(), new EquipmentFiles(List.of(), List.of()), List.of());
        }
        Map<String, byte[]> files = filesIn(file);
        byte[] document = Optional.ofNullable(files.get(DOCUMENT))
                .orElseThrow(() -> new OrganizerRuleViolationException(UNREADABLE));
        OrganizerBackup backup = organizerBackupFormat.read(document);
        List<BackedUpProof> proofs = new ArrayList<>();
        for (WarrantyProof proof : backup.contents().warranties().proofs()) {
            byte[] content = files.get(nameOf(proof));
            if (content != null) {
                proofs.add(backedUp(proof, content));
            }
        }
        List<Equipment> equipment = backup.contents().equipment().equipment();
        EquipmentFiles equipmentFiles = equipmentFilesFrom(files, equipment);
        List<NotePicture> pictures = backup.contents().notes().pictures();
        List<BackedUpNotePicture> notePictures = notePicturesFrom(files, pictures);
        return new OrganizerArchive(backup, proofs, equipmentFiles, notePictures);
    }

    private List<BackedUpNotePicture> notePicturesFrom(Map<String, byte[]> files, List<NotePicture> pictures) {
        try {
            return zippedNotePictures.picturesFrom(files, pictures);
        } catch (InvalidOrganizerValueException exception) {
            throw new OrganizerRuleViolationException(UNREADABLE);
        }
    }

    private EquipmentFiles equipmentFilesFrom(Map<String, byte[]> files, List<Equipment> equipment) {
        try {
            return zippedEquipmentFiles.filesFrom(files, equipment);
        } catch (InvalidOrganizerValueException exception) {
            throw new OrganizerRuleViolationException(UNREADABLE);
        }
    }

    private BackedUpProof backedUp(WarrantyProof proof, byte[] bytes) {
        try {
            ProofContent content = new ProofContent(bytes);
            if (content.kind() != proof.kind()) {
                throw new OrganizerRuleViolationException(UNREADABLE);
            }
            return new BackedUpProof(proof, content);
        } catch (InvalidOrganizerValueException exception) {
            throw new OrganizerRuleViolationException(UNREADABLE);
        }
    }

    private Map<String, byte[]> filesIn(byte[] file) {
        Map<String, byte[]> files = new HashMap<>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(file))) {
            for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                files.put(entry.getName(), zip.readAllBytes());
            }
        } catch (IOException | IllegalArgumentException exception) {
            throw new OrganizerRuleViolationException(UNREADABLE);
        }
        return files;
    }

    private Map<String, byte[]> entriesOf(OrganizerArchive archive) {
        byte[] document = organizerBackupFormat.write(archive.backup());
        Map<String, byte[]> equipmentFiles = zippedEquipmentFiles.entriesOf(archive.equipmentFiles());
        Map<String, byte[]> notePictures = zippedNotePictures.entriesOf(archive.notePictures());
        Map<String, byte[]> entries = new LinkedHashMap<>();
        entries.put(DOCUMENT, document);
        archive.proofs()
                .forEach(proof ->
                        entries.put(nameOf(proof.proof()), proof.content().bytes()));
        entries.putAll(equipmentFiles);
        entries.putAll(notePictures);
        return entries;
    }

    private boolean isZip(byte[] file) {
        return file.length > 1 && file[0] == 'P' && file[1] == 'K';
    }

    private String nameOf(WarrantyProof proof) {
        return switch (proof.kind()) {
            case JPEG -> PROOFS + proof.id().value() + ".jpg";
            case PDF -> PROOFS + proof.id().value() + ".pdf";
        };
    }
}
