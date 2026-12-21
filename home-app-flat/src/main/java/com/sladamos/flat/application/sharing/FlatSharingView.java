package com.sladamos.flat.application.sharing;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(requiredProperties = {"state", "invitationsAvailable", "invited"})
public record FlatSharingView(
        SharedConnectionState state,
        boolean invitationsAvailable,
        boolean invited,
        String myName,
        String partnerName) {}
