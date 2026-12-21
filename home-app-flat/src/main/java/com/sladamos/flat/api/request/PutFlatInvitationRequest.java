package com.sladamos.flat.api.request;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(requiredProperties = {"name"})
public record PutFlatInvitationRequest(String name) {}
