package com.sladamos.organizer.infrastructure.files;

import com.sladamos.organizer.domain.warranty.ProofContent;
import com.sladamos.organizer.domain.warranty.ProofStorage;
import com.sladamos.organizer.domain.warranty.WarrantyProof;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class StoredProofs implements ProofStorage {

    private static final String FOLDER = "proofs/";

    private final OrganizerFiles organizerFiles;

    public StoredProofs(OrganizerFiles organizerFiles) {
        this.organizerFiles = organizerFiles;
    }

    @Override
    public void store(WarrantyProof proof, ProofContent content) {
        OrganizerFile file = fileOf(proof);
        organizerFiles.write(file, content.bytes());
    }

    @Override
    public Optional<byte[]> load(WarrantyProof proof) {
        OrganizerFile file = fileOf(proof);
        return organizerFiles.read(file);
    }

    @Override
    public void remove(WarrantyProof proof) {
        OrganizerFile file = fileOf(proof);
        organizerFiles.delete(file);
    }

    private OrganizerFile fileOf(WarrantyProof proof) {
        String name = FOLDER + proof.id().value();
        return switch (proof.kind()) {
            case JPEG -> new OrganizerFile(name + ".jpg", "image/jpeg");
            case PDF -> new OrganizerFile(name + ".pdf", "application/pdf");
        };
    }
}
