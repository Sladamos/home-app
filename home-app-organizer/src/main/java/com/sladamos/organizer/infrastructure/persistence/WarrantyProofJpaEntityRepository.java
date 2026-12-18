package com.sladamos.organizer.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WarrantyProofJpaEntityRepository extends JpaRepository<WarrantyProofJpaEntity, UUID> {

    List<WarrantyProofJpaEntity> findAllByOrderByEntryNumber();

    List<WarrantyProofJpaEntity> findAllByWarrantyIdOrderByEntryNumber(UUID warrantyId);
}
