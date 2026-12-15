package com.sladamos.core.phone.application;

import java.time.Instant;
import java.util.UUID;

public record Phone(UUID id, String name, Instant lastSeenAt, Instant connectedAt) {}
