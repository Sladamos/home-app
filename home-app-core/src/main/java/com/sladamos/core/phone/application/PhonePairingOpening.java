package com.sladamos.core.phone.application;

import java.time.Instant;
import java.util.UUID;

public record PhonePairingOpening(UUID pairingId, String secretHash, Instant expiresAt) {}
