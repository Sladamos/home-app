package com.sladamos.finance.domain.goal;

import java.util.List;
import java.util.Optional;

public interface GoalRepository {

    List<Goal> all();

    Optional<Goal> findById(GoalId id);

    void save(Goal goal);

    void remove(GoalId id);
}
