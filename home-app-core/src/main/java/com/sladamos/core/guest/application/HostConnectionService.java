package com.sladamos.core.guest.application;

import org.springframework.stereotype.Service;

@Service
public class HostConnectionService {

    public HostConnectionService(GuestCodes guestCodes, HostCodeStore hostCodeStore, HostLink hostLink) {}

    public HostView current() {
        throw new UnsupportedOperationException();
    }

    public HostView connect(String code) {
        throw new UnsupportedOperationException();
    }

    public HostView disconnect() {
        throw new UnsupportedOperationException();
    }
}
