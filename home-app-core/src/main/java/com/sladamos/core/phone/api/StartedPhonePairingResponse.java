package com.sladamos.core.phone.api;

import java.time.Instant;

public record StartedPhonePairingResponse(String code, Instant expiresAt) {}
