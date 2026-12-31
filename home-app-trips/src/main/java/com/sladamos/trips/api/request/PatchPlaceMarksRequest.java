package com.sladamos.trips.api.request;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "PatchTripPlaceMarksRequest")
public record PatchPlaceMarksRequest(Boolean wants, Boolean been) {}
