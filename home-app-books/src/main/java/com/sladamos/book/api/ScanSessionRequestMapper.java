package com.sladamos.book.api;

import com.sladamos.book.application.scanner.EndScanSessionCommand;
import com.sladamos.book.application.scanner.ForgetScannedIsbnCommand;
import com.sladamos.book.application.scanner.StartScanSessionCommand;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class ScanSessionRequestMapper {

    public StartScanSessionCommand startCommand(UUID sessionId) {
        return new StartScanSessionCommand(sessionId);
    }

    public ForgetScannedIsbnCommand forgetCommand(UUID sessionId, String isbn) {
        return new ForgetScannedIsbnCommand(sessionId, isbn);
    }

    public EndScanSessionCommand endCommand(UUID sessionId) {
        return new EndScanSessionCommand(sessionId);
    }
}
