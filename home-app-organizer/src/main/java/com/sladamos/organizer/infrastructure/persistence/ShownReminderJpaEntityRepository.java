package com.sladamos.organizer.infrastructure.persistence;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShownReminderJpaEntityRepository extends JpaRepository<ShownReminderJpaEntity, UUID> {}
