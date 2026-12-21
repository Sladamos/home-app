package com.sladamos.flat.domain.plan;

import com.sladamos.flat.domain.flat.FlatId;
import java.util.List;
import java.util.Optional;

public interface FlatPlanRepository {

    List<FlatId> plannedFlats();

    Optional<FlatPlan> findByFlat(FlatId flatId);

    void save(FlatPlan plan);
}
