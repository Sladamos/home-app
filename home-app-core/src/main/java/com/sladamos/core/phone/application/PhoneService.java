package com.sladamos.core.phone.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class PhoneService {

    private static final Duration LONGEST_BREAK = Duration.ofDays(90);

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
        Instant oldestUse = clock.instant().minus(LONGEST_BREAK);
        phoneRelay.disconnectUnusedSince(oldestUse);
        List<PhoneView> phones = phoneRelay.phones().stream()
                .map(phone -> new PhoneView(
                        phone.id(),
                        phone.name(),
                        phone.lastSeenAt(),
                        phone.lastSeenAt().plus(LONGEST_BREAK)))
                .toList();
        return new PhonesView(true, phoneAppDownload.url(), phones);
    }

    public void disconnect(UUID phoneId) {
        phoneRelay.disconnect(phoneId);
    }
}
