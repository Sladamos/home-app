package com.sladamos.flat.application.flat;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(requiredProperties = {"rent", "administration", "utilities", "deposit", "commission"})
public record FlatCostsView(int rent, int administration, int utilities, int deposit, int commission) {}
