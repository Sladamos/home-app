package com.sladamos.sport.api.request;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "SportSwimPlaceRequest")
public record SwimPlaceRequest(String name, Integer poolLength) {}
