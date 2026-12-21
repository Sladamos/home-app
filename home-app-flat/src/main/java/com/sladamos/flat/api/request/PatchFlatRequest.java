package com.sladamos.flat.api.request;

import com.sladamos.flat.domain.flat.FlatStatus;

public record PatchFlatRequest(FlatStatus status, String notes) {}
