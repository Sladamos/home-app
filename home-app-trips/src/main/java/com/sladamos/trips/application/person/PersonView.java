package com.sladamos.trips.application.person;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "TripsPersonView",
        requiredProperties = {"id", "name", "owner", "me", "active"})
public record PersonView(String id, String name, boolean owner, boolean me, boolean active) {}
