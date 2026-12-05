package com.sladamos.book.api;

import com.sladamos.book.api.request.StartScanSessionRequest;
import com.sladamos.book.application.scanner.StartScanSessionCommand;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class ScannerRequestMapper {

    private static final int LONGEST_COVER_TITLE = 120;

    public StartScanSessionCommand startScanSessionCommand(UUID sessionId, StartScanSessionRequest request) {
        Optional<String> coverFor = Optional.ofNullable(request)
                .map(StartScanSessionRequest::coverFor)
                .map(String::strip)
                .filter(title -> !title.isEmpty())
                .map(this::shortened);
        return new StartScanSessionCommand(sessionId, coverFor);
    }

    private String shortened(String title) {
        return title.length() > LONGEST_COVER_TITLE ? title.substring(0, LONGEST_COVER_TITLE) : title;
    }
}
