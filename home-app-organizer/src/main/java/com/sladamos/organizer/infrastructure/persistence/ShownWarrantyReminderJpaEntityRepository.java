package com.sladamos.organizer.infrastructure.persistence;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShownWarrantyReminderJpaEntityRepository extends JpaRepository<ShownWarrantyReminderJpaEntity, UUID> {}
