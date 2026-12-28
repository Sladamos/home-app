package com.sladamos.sport.api.request;

import com.sladamos.sport.domain.swim.SwimStyle;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

@Schema(name = "PutSportSwimRequest")
public record PutSwimRequest(
        LocalDate day, SwimPlaceRequest place, SwimEffortRequest effort, SwimStyle style, String note) {}
