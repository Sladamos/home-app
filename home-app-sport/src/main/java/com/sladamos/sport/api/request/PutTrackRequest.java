package com.sladamos.sport.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(
        name = "PutSportTrackRequest",
        requiredProperties = {"points"})
public record PutTrackRequest(List<TrackPointRequest> points) {}
