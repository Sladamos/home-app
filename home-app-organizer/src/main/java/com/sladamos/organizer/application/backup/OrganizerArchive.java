package com.sladamos.organizer.application.backup;

import java.util.List;

public record OrganizerArchive(
        OrganizerBackup backup,
        List<BackedUpProof> proofs,
        EquipmentFiles equipmentFiles,
        NoteFiles noteFiles) {

    public OrganizerArchive {
        proofs = List.copyOf(proofs);
    }
}
