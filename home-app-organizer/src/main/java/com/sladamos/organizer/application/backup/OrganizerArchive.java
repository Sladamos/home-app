package com.sladamos.organizer.application.backup;

import java.util.List;

public record OrganizerArchive(
        OrganizerBackup backup,
        List<BackedUpProof> proofs,
        EquipmentFiles equipmentFiles,
        List<BackedUpNotePicture> notePictures) {

    public OrganizerArchive {
        proofs = List.copyOf(proofs);
        notePictures = List.copyOf(notePictures);
    }
}
