package com.sladamos.flat.api.request;

import com.sladamos.flat.domain.plan.FlatPlanLayout;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(requiredProperties = {"revision", "layout"})
public record PutFlatPlanRequest(int revision, FlatPlanLayout layout) {}
