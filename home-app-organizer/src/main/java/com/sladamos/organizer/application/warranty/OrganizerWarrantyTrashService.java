package com.sladamos.organizer.application.warranty;

import com.sladamos.organizer.domain.warranty.ProofStorage;
import com.sladamos.organizer.domain.warranty.Warranty;
import com.sladamos.organizer.domain.warranty.WarrantyId;
import com.sladamos.organizer.domain.warranty.WarrantyProof;
import com.sladamos.organizer.domain.warranty.WarrantyProofRepository;
import com.sladamos.organizer.domain.warranty.WarrantyRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class OrganizerWarrantyTrashService {

    private final WarrantyRepository warrantyRepository;
    private final WarrantyProofRepository warrantyProofRepository;
    private final ProofStorage proofStorage;
    private final WarrantyViewMapper warrantyViewMapper;
    private final Clock clock;

    public OrganizerWarrantyTrashService(
            WarrantyRepository warrantyRepository,
            WarrantyProofRepository warrantyProofRepository,
            ProofStorage proofStorage,
            WarrantyViewMapper warrantyViewMapper,
            @Qualifier("organizerClock") Clock clock) {
        this.warrantyRepository = warrantyRepository;
        this.warrantyProofRepository = warrantyProofRepository;
        this.proofStorage = proofStorage;
        this.warrantyViewMapper = warrantyViewMapper;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<TrashedWarrantyView> all() {
        return warrantyRepository.trashed().stream()
                .map(warrantyViewMapper::trashedViewOf)
                .toList();
    }

    public void moveToTrash(WarrantyId id) {
        Warranty warranty = warrantyRepository.get(id);
        LocalDate today = LocalDate.now(clock);
        Warranty trashed = warranty.trashed(today);
        warrantyRepository.save(trashed);
    }

    public void restore(WarrantyId id) {
        Warranty warranty = warrantyRepository.get(id);
        Warranty restored = warranty.restored();
        warrantyRepository.save(restored);
    }

    public void empty() {
        List<Warranty> trashed = warrantyRepository.trashed();
        trashed.forEach(this::removeForGood);
    }

    public void purgeExpired() {
        LocalDate today = LocalDate.now(clock);
        List<Warranty> trashed = warrantyRepository.trashed();
        trashed.stream().filter(warranty -> warranty.isDueForPurge(today)).forEach(this::removeForGood);
    }

    private void removeForGood(Warranty warranty) {
        List<WarrantyProof> proofs = warrantyProofRepository.ofWarranty(warranty.id());
        proofs.forEach(proofStorage::remove);
        warrantyRepository.remove(warranty.id());
    }
}
