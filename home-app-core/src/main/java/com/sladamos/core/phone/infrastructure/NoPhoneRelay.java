package com.sladamos.core.phone.infrastructure;

import com.sladamos.core.phone.application.Phone;
import com.sladamos.core.phone.application.PhonePairingOpening;
import com.sladamos.core.phone.application.PhonePairingRecord;
import com.sladamos.core.phone.application.PhoneRelay;
import com.sladamos.core.phone.application.PhonesUnavailableException;
import com.sladamos.core.phone.application.RelayAddress;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class NoPhoneRelay implements PhoneRelay {

    @Override
    public Optional<RelayAddress> address() {
        return Optional.empty();
    }

    @Override
    public void openPairing(PhonePairingOpening phonePairingOpening) {
        throw new PhonesUnavailableException();
    }

    @Override
    public Optional<PhonePairingRecord> pairing(UUID pairingId) {
        throw new PhonesUnavailableException();
    }

    @Override
    public boolean connectWaitingPhone(UUID pairingId, Instant now) {
        throw new PhonesUnavailableException();
    }

    @Override
    public void closePairing(UUID pairingId) {
        throw new PhonesUnavailableException();
    }

    @Override
    public void closeExpiredPairings(Instant now) {
        throw new PhonesUnavailableException();
    }

    @Override
    public List<Phone> phones() {
        return List.of();
    }

    @Override
    public void disconnect(UUID phoneId) {
        throw new PhonesUnavailableException();
    }

    @Override
    public void disconnectConnectedBefore(Instant connectedAt) {
        throw new PhonesUnavailableException();
    }
}
