package com.sladamos.book.application.scanner;

import org.springframework.stereotype.Service;

@Service
public class ScannerStatusService {

    private final ScanRelay scanRelay;

    public ScannerStatusService(ScanRelay scanRelay) {
        this.scanRelay = scanRelay;
    }

    public ScannerStatus status() {
        if (!scanRelay.isAvailable()) {
            return new ScannerStatus(false, null);
        }
        scanRelay.moveScansToWaiting();
        WaitingScans waitingScans = scanRelay.waiting();
        return new ScannerStatus(true, waitingScans);
    }
}
