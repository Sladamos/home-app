package com.sladamos.sport.application.swim;

import com.sladamos.sport.domain.swim.SwimStyle;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.UUID;

@Schema(
        name = "SportTrashedSwimView",
        requiredProperties = {"id", "day", "place", "effort", "style", "trashedOn", "purgedOn"})
public record TrashedSwimView(
        UUID id,
        LocalDate day,
        SwimPlaceView place,
        SwimEffortView effort,
        SwimStyle style,
        LocalDate trashedOn,
        LocalDate purgedOn) {}
