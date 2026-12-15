package com.sladamos.core.phone.application;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PhoneRelay {

    Optional<RelayAddress> address();

    void openPairing(PhonePairingOpening phonePairingOpening);

    Optional<PhonePairingRecord> pairing(UUID pairingId);

    boolean connectWaitingPhone(UUID pairingId, Instant now);

    void closePairing(UUID pairingId);

    void closeExpiredPairings(Instant now);

    List<Phone> phones();

    void disconnect(UUID phoneId);

    void disconnectConnectedBefore(Instant connectedAt);
}
