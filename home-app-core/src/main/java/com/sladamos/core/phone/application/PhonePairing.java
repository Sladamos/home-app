package com.sladamos.core.phone.application;

import java.util.UUID;

public record PhonePairing(UUID pairingId, PhoneSecret secret) {}
