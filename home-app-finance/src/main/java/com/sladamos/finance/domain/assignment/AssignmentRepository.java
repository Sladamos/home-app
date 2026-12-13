package com.sladamos.finance.domain.assignment;

import com.sladamos.finance.domain.account.AccountId;
import java.util.List;
import java.util.Optional;

public interface AssignmentRepository {

    List<Assignment> newestFirst();

    Optional<Assignment> findById(AssignmentId id);

    void save(Assignment assignment);

    void remove(AssignmentId id);

    boolean usesAccount(AccountId id);
}
