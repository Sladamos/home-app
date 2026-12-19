package com.sladamos.organizer.application.backup;

import com.sladamos.organizer.domain.page.NotePicture;
import com.sladamos.organizer.domain.contents.OrganizerContents;
import com.sladamos.organizer.domain.equipment.Equipment;
import com.sladamos.organizer.domain.warranty.ProofContent;
import com.sladamos.organizer.domain.warranty.ProofStorage;
import com.sladamos.organizer.domain.warranty.WarrantyProof;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OrganizerArchiveService {

    private static final Logger log = LoggerFactory.getLogger(OrganizerArchiveService.class);

    private final OrganizerBackupService organizerBackupService;
    private final OrganizerArchiveFormat organizerArchiveFormat;
    private final ProofStorage proofStorage;
    private final EquipmentFilesService equipmentFilesService;
    private final NotePictureFilesService notePictureFilesService;

    public OrganizerArchiveService(
            OrganizerBackupService organizerBackupService,
            OrganizerArchiveFormat organizerArchiveFormat,
            ProofStorage proofStorage,
            EquipmentFilesService equipmentFilesService,
            NotePictureFilesService notePictureFilesService) {
        this.organizerBackupService = organizerBackupService;
        this.organizerArchiveFormat = organizerArchiveFormat;
        this.proofStorage = proofStorage;
        this.equipmentFilesService = equipmentFilesService;
        this.notePictureFilesService = notePictureFilesService;
    }

    @Transactional(readOnly = true)
    public OrganizerBackupFile create() {
        OrganizerBackup backup = organizerBackupService.current();
        List<BackedUpProof> proofs = backup.contents().warranties().proofs().stream()
                .map(this::backedUp)
                .flatMap(Optional::stream)
                .toList();
        List<Equipment> equipment = backup.contents().equipment().equipment();
        EquipmentFiles equipmentFiles = equipmentFilesService.filesOf(equipment);
        List<NotePicture> pictures = backup.contents().notes().pictures();
        List<BackedUpNotePicture> notePictures = notePictureFilesService.filesOf(pictures);
        OrganizerArchive archive = new OrganizerArchive(backup, proofs, equipmentFiles, notePictures);
        byte[] content = organizerArchiveFormat.write(archive);
        String name = organizerBackupService.nameOf(backup) + ".zip";
        return new OrganizerBackupFile(name, content);
    }

    @Transactional(readOnly = true)
    public OrganizerBackupSummaryView summaryOf(byte[] file) {
        OrganizerBackup backup = organizerArchiveFormat.read(file).backup();
        OrganizerContents contents = backup.contents();
        int tasks = contents.tasks().size();
        int warranties = contents.warranties().warranties().size();
        int stickyNotes = contents.notes().stickyNotes().size();
        int notePages = contents.notes().pages().size();
        int equipment = contents.equipment().equipment().size();
        return new OrganizerBackupSummaryView(backup.createdAt(), tasks, warranties, stickyNotes, notePages, equipment);
    }

    public void restore(byte[] file) {
        OrganizerArchive archive = organizerArchiveFormat.read(file);
        archive.proofs().forEach(backedUp -> proofStorage.store(backedUp.proof(), backedUp.content()));
        equipmentFilesService.store(archive.equipmentFiles());
        notePictureFilesService.store(archive.notePictures());
        organizerBackupService.replaceWith(archive.backup());
    }

    private Optional<BackedUpProof> backedUp(WarrantyProof proof) {
        Optional<byte[]> stored = proofStorage.load(proof);
        if (stored.isEmpty()) {
            log.warn(
                    "The file of the proof {} is missing, so the backup has only its name",
                    proof.id().value());
        }
        return stored.map(ProofContent::new).map(content -> new BackedUpProof(proof, content));
    }
}
