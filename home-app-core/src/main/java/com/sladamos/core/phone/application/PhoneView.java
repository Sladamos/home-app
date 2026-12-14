package com.sladamos.core.phone.application;

import java.time.Instant;
import java.util.UUID;

public record PhoneView(UUID id, String name, Instant lastSeenAt, Instant disconnectsAt) {}
