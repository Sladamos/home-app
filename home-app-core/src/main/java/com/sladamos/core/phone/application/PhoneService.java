package com.sladamos.core.phone.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class PhoneService {

    private static final Duration CONNECTED_FOR = Duration.ofDays(30);

    private final PhoneRelay phoneRelay;

    private final PhoneAppDownload phoneAppDownload;

    private final Clock clock = Clock.systemUTC();

    public PhoneService(PhoneRelay phoneRelay, PhoneAppDownload phoneAppDownload) {
        this.phoneRelay = phoneRelay;
        this.phoneAppDownload = phoneAppDownload;
    }

    public PhonesView phones() {
        if (phoneRelay.address().isEmpty()) {
            return new PhonesView(false, phoneAppDownload.url(), List.of());
        }
        Instant oldestConnection = clock.instant().minus(CONNECTED_FOR);
        phoneRelay.disconnectConnectedBefore(oldestConnection);
        List<PhoneView> phones = phoneRelay.phones().stream()
                .map(phone -> new PhoneView(
                        phone.id(),
                        phone.name(),
                        phone.lastSeenAt(),
                        phone.connectedAt().plus(CONNECTED_FOR)))
                .toList();
        return new PhonesView(true, phoneAppDownload.url(), phones);
    }

    public void disconnect(UUID phoneId) {
        phoneRelay.disconnect(phoneId);
    }
}
