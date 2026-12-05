package com.sladamos.book.application.scanner;

import org.springframework.stereotype.Service;

@Service
public class ScannerStatusService {

    private final ScanRelay scanRelay;

    private final PhoneAppDownload phoneAppDownload;

    public ScannerStatusService(ScanRelay scanRelay, PhoneAppDownload phoneAppDownload) {
        this.scanRelay = scanRelay;
        this.phoneAppDownload = phoneAppDownload;
    }

    public ScannerStatus status() {
        boolean available = scanRelay.address().isPresent();
        return new ScannerStatus(available, phoneAppDownload.url());
    }
}
