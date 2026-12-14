package com.sladamos.core.phone.application;

import java.time.Instant;
import java.util.Optional;

public record PhonePairingRecord(Instant expiresAt, Optional<WaitingPhone> waitingPhone) {}
