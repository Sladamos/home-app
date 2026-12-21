package com.sladamos.flat.application.preference;

import com.sladamos.flat.domain.requirement.Criterion;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(requiredProperties = {"criterion", "weight", "required"})
public record FlatRequirementView(Criterion criterion, int weight, boolean required, Integer limit) {}
