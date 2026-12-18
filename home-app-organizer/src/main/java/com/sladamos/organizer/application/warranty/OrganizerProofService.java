package com.sladamos.organizer.application.warranty;

import com.sladamos.organizer.application.PutOutcome;
import com.sladamos.organizer.domain.exception.OrganizerNotFoundException;
import com.sladamos.organizer.domain.exception.OrganizerRuleViolationException;
import com.sladamos.organizer.domain.warranty.ProofId;
import com.sladamos.organizer.domain.warranty.ProofStorage;
import com.sladamos.organizer.domain.warranty.Warranty;
import com.sladamos.organizer.domain.warranty.WarrantyId;
import com.sladamos.organizer.domain.warranty.WarrantyProof;
import com.sladamos.organizer.domain.warranty.WarrantyProofRepository;
import com.sladamos.organizer.domain.warranty.WarrantyRepository;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OrganizerProofService {

    private final WarrantyRepository warrantyRepository;
    private final WarrantyProofRepository warrantyProofRepository;
    private final ProofStorage proofStorage;

    public OrganizerProofService(
            WarrantyRepository warrantyRepository,
            WarrantyProofRepository warrantyProofRepository,
            ProofStorage proofStorage) {
        this.warrantyRepository = warrantyRepository;
        this.warrantyProofRepository = warrantyProofRepository;
        this.proofStorage = proofStorage;
    }

    public PutOutcome add(AddProofCommand command) {
        WarrantyProof proof = command.proof();
        Warranty warranty = warrantyRepository.get(proof.warrantyId());
        warranty.requireOutsideTrash();
        Optional<WarrantyProof> existing = warrantyProofRepository.findById(proof.id());
        if (existing.isPresent()) {
            requireOwner(existing.get(), proof.warrantyId());
            return PutOutcome.ALREADY_EXISTED;
        }
        proofStorage.store(proof, command.content());
        warrantyProofRepository.save(proof);
        return PutOutcome.CREATED;
    }

    @Transactional(readOnly = true)
    public ProofFile file(WarrantyId warrantyId, ProofId id) {
        WarrantyProof proof = warrantyProofRepository
                .findById(id)
                .filter(known -> known.belongsTo(warrantyId))
                .orElseThrow(() -> new OrganizerNotFoundException("organizer.proof.notFound"));
        byte[] content =
                proofStorage.load(proof).orElseThrow(() -> new OrganizerNotFoundException("organizer.proof.notFound"));
        return new ProofFile(proof, content);
    }

    public void remove(WarrantyId warrantyId, ProofId id) {
        Warranty warranty = warrantyRepository.get(warrantyId);
        warranty.requireOutsideTrash();
        Optional<WarrantyProof> existing = warrantyProofRepository.findById(id);
        if (existing.isEmpty()) {
            return;
        }
        requireOwner(existing.get(), warrantyId);
        proofStorage.remove(existing.get());
        warrantyProofRepository.remove(id);
    }

    private void requireOwner(WarrantyProof proof, WarrantyId warrantyId) {
        if (!proof.belongsTo(warrantyId)) {
            throw new OrganizerRuleViolationException("organizer.proof.otherWarranty");
        }
    }
}
