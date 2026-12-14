package com.sladamos.book.application.scanner;

import org.springframework.stereotype.Service;

@Service
public class ScannerStatusService {

    private final ScanRelay scanRelay;

    public ScannerStatusService(ScanRelay scanRelay) {
        this.scanRelay = scanRelay;
    }

    public ScannerStatus status() {
        boolean available = scanRelay.isAvailable();
        return new ScannerStatus(available);
    }
}
