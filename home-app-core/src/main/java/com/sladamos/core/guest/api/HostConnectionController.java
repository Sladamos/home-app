package com.sladamos.core.guest.api;

import com.sladamos.core.guest.application.HostConnectionService;
import com.sladamos.core.guest.application.HostView;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/core/host-connection")
@Tag(name = "Guests")
public class HostConnectionController {

    private final HostConnectionService hostConnectionService;

    public HostConnectionController(HostConnectionService hostConnectionService) {
        this.hostConnectionService = hostConnectionService;
    }

    @GetMapping
    public HostView hostConnection() {
        return hostConnectionService.current();
    }

    @PutMapping
    public HostView connect(@RequestBody HostConnectionRequest request) {
        return hostConnectionService.connect(request.code());
    }

    @DeleteMapping
    public HostView disconnect() {
        return hostConnectionService.disconnect();
    }
}
