package com.sladamos.flat.api.request;

public record FlatCostsRequest(
        Integer rent, Integer administration, Integer utilities, Integer deposit, Integer commission) {}
