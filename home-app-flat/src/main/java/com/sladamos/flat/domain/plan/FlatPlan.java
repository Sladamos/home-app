package com.sladamos.flat.domain.plan;

import com.sladamos.flat.domain.exception.FlatRuleViolationException;
import com.sladamos.flat.domain.flat.FlatId;

public record FlatPlan(FlatId flatId, int revision, FlatPlanLayout layout) {

    public FlatPlan(FlatId flatId) {
        this(flatId, 0, new FlatPlanLayout());
    }

    public FlatPlan changed(FlatPlan next) {
        if (next.revision != revision) {
            throw new FlatRuleViolationException("flat.plan.changedElsewhere");
        }
        return new FlatPlan(flatId, revision + 1, next.layout);
    }
}
