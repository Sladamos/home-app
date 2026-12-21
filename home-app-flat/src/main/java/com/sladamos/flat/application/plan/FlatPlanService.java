package com.sladamos.flat.application.plan;

import com.sladamos.flat.application.FlatTransactional;
import com.sladamos.flat.domain.flat.FlatId;
import com.sladamos.flat.domain.flat.FlatRepository;
import com.sladamos.flat.domain.plan.FlatPlan;
import com.sladamos.flat.domain.plan.FlatPlanRepository;
import org.springframework.stereotype.Service;

@Service
@FlatTransactional
public class FlatPlanService {

    private final FlatPlanRepository flatPlanRepository;
    private final FlatRepository flatRepository;

    public FlatPlanService(FlatPlanRepository flatPlanRepository, FlatRepository flatRepository) {
        this.flatPlanRepository = flatPlanRepository;
        this.flatRepository = flatRepository;
    }

    @FlatTransactional(readOnly = true)
    public FlatPlanView planOf(FlatId flatId) {
        FlatPlan plan = currentPlan(flatId);
        return viewOf(plan);
    }

    public FlatPlanView put(FlatPlan plan) {
        FlatPlan current = currentPlan(plan.flatId());
        FlatPlan changed = current.changed(plan);
        flatPlanRepository.save(changed);
        return viewOf(changed);
    }

    private FlatPlan currentPlan(FlatId flatId) {
        flatRepository.get(flatId);
        return flatPlanRepository.findByFlat(flatId).orElseGet(() -> new FlatPlan(flatId));
    }

    private FlatPlanView viewOf(FlatPlan plan) {
        return new FlatPlanView(plan.revision(), plan.layout());
    }
}
