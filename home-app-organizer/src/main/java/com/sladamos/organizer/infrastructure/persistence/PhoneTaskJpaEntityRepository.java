package com.sladamos.organizer.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PhoneTaskJpaEntityRepository extends JpaRepository<PhoneTaskJpaEntity, UUID> {

    List<PhoneTaskJpaEntity> findAllByOrderByEntryNumber();
}
