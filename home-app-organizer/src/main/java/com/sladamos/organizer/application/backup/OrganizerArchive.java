package com.sladamos.organizer.application.backup;

import java.util.List;

public record OrganizerArchive(OrganizerBackup backup, List<BackedUpProof> proofs) {

    public OrganizerArchive {
        proofs = List.copyOf(proofs);
    }
}
