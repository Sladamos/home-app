package com.sladamos.core.phone.application;

import java.time.Instant;

public record StartedPhonePairing(byte[] codePng, Instant expiresAt) {}
