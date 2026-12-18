package com.sladamos.organizer.infrastructure.persistence;

import com.sladamos.organizer.domain.warranty.ProofId;
import com.sladamos.organizer.domain.warranty.WarrantyId;
import com.sladamos.organizer.domain.warranty.WarrantyProof;
import com.sladamos.organizer.domain.warranty.WarrantyProofRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class JpaWarrantyProofRepository implements WarrantyProofRepository {

    private final WarrantyProofJpaEntityRepository warrantyProofJpaEntityRepository;
    private final WarrantyPersistenceMapper warrantyPersistenceMapper;

    public JpaWarrantyProofRepository(
            WarrantyProofJpaEntityRepository warrantyProofJpaEntityRepository,
            WarrantyPersistenceMapper warrantyPersistenceMapper) {
        this.warrantyProofJpaEntityRepository = warrantyProofJpaEntityRepository;
        this.warrantyPersistenceMapper = warrantyPersistenceMapper;
    }

    @Override
    public List<WarrantyProof> all() {
        return warrantyProofJpaEntityRepository.findAllByOrderByEntryNumber().stream()
                .map(warrantyPersistenceMapper::toProof)
                .toList();
    }

    @Override
    public List<WarrantyProof> ofWarranty(WarrantyId warrantyId) {
        return warrantyProofJpaEntityRepository.findAllByWarrantyIdOrderByEntryNumber(warrantyId.value()).stream()
                .map(warrantyPersistenceMapper::toProof)
                .toList();
    }

    @Override
    public Optional<WarrantyProof> findById(ProofId id) {
        return warrantyProofJpaEntityRepository.findById(id.value()).map(warrantyPersistenceMapper::toProof);
    }

    @Override
    public void save(WarrantyProof proof) {
        UUID id = proof.id().value();
        WarrantyProofJpaEntity entity =
                warrantyProofJpaEntityRepository.findById(id).orElseGet(() -> new WarrantyProofJpaEntity(id));
        warrantyPersistenceMapper.copy(proof, entity);
        warrantyProofJpaEntityRepository.saveAndFlush(entity);
    }

    @Override
    public void remove(ProofId id) {
        warrantyProofJpaEntityRepository.deleteById(id.value());
        warrantyProofJpaEntityRepository.flush();
    }
}
