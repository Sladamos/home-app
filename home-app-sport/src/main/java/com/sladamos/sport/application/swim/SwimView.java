package com.sladamos.sport.application.swim;

import com.sladamos.sport.domain.swim.SwimStyle;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.UUID;

@Schema(
        name = "SportSwimView",
        requiredProperties = {"id", "day", "place", "effort", "style", "note"})
public record SwimView(
        UUID id, LocalDate day, SwimPlaceView place, SwimEffortView effort, SwimStyle style, String note) {}
