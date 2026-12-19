package com.sladamos.organizer.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TaskCompletionJpaEntityRepository extends JpaRepository<TaskCompletionJpaEntity, UUID> {

    List<TaskCompletionJpaEntity> findAllByOrderByDoneOnDescRecordedAtDescEntryNumberDesc();

    List<TaskCompletionJpaEntity> findAllByTaskIdOrderByRecordedAtDescEntryNumberDesc(UUID taskId);

    Optional<TaskCompletionJpaEntity> findFirstByTaskIdOrderByRecordedAtDescEntryNumberDesc(UUID taskId);
}
