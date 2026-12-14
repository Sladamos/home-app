package com.sladamos.core.phone.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class PhonePairingService {

    private static final Duration CODE_LIFE = Duration.ofMinutes(5);

    private final PhoneRelay phoneRelay;

    private final PairingCodePicture pairingCodePicture;

    private final Clock clock = Clock.systemUTC();

    private final PhoneSecrets phoneSecrets = new PhoneSecrets();

    private final PairingCodeText pairingCodeText = new PairingCodeText();

    public PhonePairingService(PhoneRelay phoneRelay, PairingCodePicture pairingCodePicture) {
        this.phoneRelay = phoneRelay;
        this.pairingCodePicture = pairingCodePicture;
    }

    public StartedPhonePairing start(UUID pairingId) {
        RelayAddress relayAddress = phoneRelay.address().orElseThrow(PhonesUnavailableException::new);
        Instant now = clock.instant();
        Instant expiresAt = now.plus(CODE_LIFE);
        PhoneSecret secret = phoneSecrets.newSecret();
        phoneRelay.closeExpiredPairings(now);
        phoneRelay.openPairing(new PhonePairingOpening(pairingId, secret.hash(), expiresAt));
        PhonePairing phonePairing = new PhonePairing(pairingId, secret);
        String pairingCode = pairingCodeText.of(relayAddress, phonePairing);
        byte[] codePng = pairingCodePicture.pngOf(pairingCode);
        return new StartedPhonePairing(codePng, expiresAt);
    }

    public PhonePairingView pairing(UUID pairingId) {
        PhonePairingRecord pairing =
                phoneRelay.pairing(pairingId).orElseThrow(() -> new PhonePairingNotFoundException(pairingId));
        boolean expired = !pairing.expiresAt().isAfter(clock.instant());
        WaitingPhone waitingPhone = pairing.waitingPhone().orElse(null);
        return new PhonePairingView(pairing.expiresAt(), expired, waitingPhone);
    }

    public void confirm(UUID pairingId) {
        boolean connected = phoneRelay.connectWaitingPhone(pairingId, clock.instant());
        if (!connected) {
            throw new PhonePairingNotFoundException(pairingId);
        }
    }

    public void cancel(UUID pairingId) {
        phoneRelay.closePairing(pairingId);
    }
}
