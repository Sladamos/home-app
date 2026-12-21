package com.sladamos.flat.api.request;

import com.sladamos.flat.domain.plan.FurnitureSize;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(requiredProperties = {"name", "look", "color", "size"})
public record PutOwnFurnitureRequest(String name, String look, String color, FurnitureSize size) {}
