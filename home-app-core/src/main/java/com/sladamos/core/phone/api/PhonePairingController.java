package com.sladamos.core.phone.api;

import com.sladamos.core.phone.application.PhonePairingService;
import com.sladamos.core.phone.application.PhonePairingView;
import com.sladamos.core.phone.application.StartedPhonePairing;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Base64;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/core/phone-pairings/{pairingId}")
@Tag(name = "Phones")
public class PhonePairingController {

    private static final String PNG_DATA_PREFIX = "data:image/png;base64,";

    private final PhonePairingService phonePairingService;

    public PhonePairingController(PhonePairingService phonePairingService) {
        this.phonePairingService = phonePairingService;
    }

    @PutMapping
    public StartedPhonePairingResponse startPhonePairing(@PathVariable UUID pairingId) {
        StartedPhonePairing startedPhonePairing = phonePairingService.start(pairingId);
        String code = PNG_DATA_PREFIX + Base64.getEncoder().encodeToString(startedPhonePairing.codePng());
        return new StartedPhonePairingResponse(code, startedPhonePairing.expiresAt());
    }

    @GetMapping
    public PhonePairingView phonePairing(@PathVariable UUID pairingId) {
        return phonePairingService.pairing(pairingId);
    }

    @PutMapping("/confirmation")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void confirmPhonePairing(@PathVariable UUID pairingId) {
        phonePairingService.confirm(pairingId);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelPhonePairing(@PathVariable UUID pairingId) {
        phonePairingService.cancel(pairingId);
    }
}
