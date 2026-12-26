package com.sladamos.sport.application.swim;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "SportSwimPlaceView",
        requiredProperties = {"name"})
public record SwimPlaceView(String name, Integer poolLength) {}
