package com.sladamos.sport.application.trail;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "SportMapLayerView",
        requiredProperties = {"address", "attribution", "maxZoom"})
public record MapLayerView(String address, String attribution, int maxZoom) {}
