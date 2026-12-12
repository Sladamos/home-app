package com.sladamos.finance.infrastructure.persistence;

import com.sladamos.finance.domain.account.AccountId;
import com.sladamos.finance.domain.assignment.Assignment;
import com.sladamos.finance.domain.assignment.AssignmentId;
import com.sladamos.finance.domain.assignment.AssignmentRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class JpaAssignmentRepository implements AssignmentRepository {

    private final AssignmentJpaEntityRepository assignmentJpaEntityRepository;
    private final AssignmentPersistenceMapper assignmentPersistenceMapper;

    public JpaAssignmentRepository(
            AssignmentJpaEntityRepository assignmentJpaEntityRepository,
            AssignmentPersistenceMapper assignmentPersistenceMapper) {
        this.assignmentJpaEntityRepository = assignmentJpaEntityRepository;
        this.assignmentPersistenceMapper = assignmentPersistenceMapper;
    }

    @Override
    public List<Assignment> newestFirst() {
        return assignmentJpaEntityRepository.findAllByOrderByDateDescEntryNumberDesc().stream()
                .map(assignmentPersistenceMapper::toAssignment)
                .toList();
    }

    @Override
    public Optional<Assignment> findById(AssignmentId id) {
        return assignmentJpaEntityRepository.findById(id.value()).map(assignmentPersistenceMapper::toAssignment);
    }

    @Override
    public void save(Assignment assignment) {
        UUID id = assignment.id().value();
        AssignmentJpaEntity entity =
                assignmentJpaEntityRepository.findById(id).orElseGet(() -> new AssignmentJpaEntity(id));
        assignmentPersistenceMapper.copy(assignment, entity);
        assignmentJpaEntityRepository.save(entity);
    }

    @Override
    public void remove(AssignmentId id) {
        assignmentJpaEntityRepository.deleteById(id.value());
    }

    @Override
    public boolean usesAccount(AccountId id) {
        return assignmentJpaEntityRepository.existsByAccountId(id.value());
    }
}
