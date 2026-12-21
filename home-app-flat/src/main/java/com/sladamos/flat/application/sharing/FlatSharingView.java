package com.sladamos.flat.application.sharing;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(requiredProperties = {"state", "invitationsAvailable", "invited"})
public record FlatSharingView(
        SharedConnectionState state,
        boolean invitationsAvailable,
        boolean invited,
        String myName,
        String partnerName) {}
