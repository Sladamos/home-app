package com.sladamos.core.phone.application;

import java.time.Instant;

public record PhonePairingView(Instant expiresAt, boolean expired, WaitingPhone waitingPhone) {}
