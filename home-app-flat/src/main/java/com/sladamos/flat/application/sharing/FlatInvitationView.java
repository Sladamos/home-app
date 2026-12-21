package com.sladamos.flat.application.sharing;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(requiredProperties = {"code"})
public record FlatInvitationView(String code) {}
