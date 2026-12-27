package com.sladamos.sport.application.trail;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "SportMapSettingsView",
        requiredProperties = {"street", "topographic", "hikingTrails", "cyclingTrails", "seaMarks", "windAddress"})
public record MapSettingsView(
        MapLayerView street,
        MapLayerView topographic,
        MapLayerView hikingTrails,
        MapLayerView cyclingTrails,
        MapLayerView seaMarks,
        String windAddress) {}
