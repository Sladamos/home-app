package com.sladamos.flat.api.request;

import com.sladamos.flat.domain.visit.VisitAnswer;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(requiredProperties = {"answer"})
public record PutVisitCheckRequest(VisitAnswer answer) {}
