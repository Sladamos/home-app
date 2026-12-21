package com.sladamos.flat.api.request;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(requiredProperties = {"code", "name"})
public record PutFlatConnectionRequest(String code, String name) {}
