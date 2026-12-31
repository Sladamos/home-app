package com.sladamos.core.guest.api;

import com.sladamos.core.guest.application.ChangeGuestCommand;
import com.sladamos.core.guest.application.GuestCodeView;
import com.sladamos.core.guest.application.GuestName;
import com.sladamos.core.guest.application.GuestService;
import com.sladamos.core.guest.application.GuestsView;
import com.sladamos.core.guest.application.PutGuestCommand;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/core/guests")
@Tag(name = "Guests")
public class GuestController {

    private final GuestService guestService;
    private final GuestRequestMapper guestRequestMapper;

    public GuestController(GuestService guestService, GuestRequestMapper guestRequestMapper) {
        this.guestService = guestService;
        this.guestRequestMapper = guestRequestMapper;
    }

    @GetMapping
    public GuestsView guests() {
        return guestService.guests();
    }

    @PutMapping("/host")
    public GuestsView nameHost(@RequestBody GuestHostRequest request) {
        GuestName name = new GuestName(request.name());
        return guestService.nameHost(name);
    }

    @PutMapping("/{guestId}")
    public GuestsView putGuest(@PathVariable UUID guestId, @RequestBody PutGuestRequest request) {
        PutGuestCommand command = guestRequestMapper.toPutCommand(guestId, request);
        return guestService.put(command);
    }

    @PatchMapping("/{guestId}")
    public GuestsView changeGuest(@PathVariable UUID guestId, @RequestBody PatchGuestRequest request) {
        ChangeGuestCommand command = guestRequestMapper.toChangeCommand(guestId, request);
        return guestService.change(command);
    }

    @PostMapping("/{guestId}/codes")
    @ResponseStatus(HttpStatus.CREATED)
    public GuestCodeView newCode(@PathVariable UUID guestId) {
        return guestService.newCode(guestId);
    }

    @DeleteMapping("/{guestId}")
    public GuestsView removeGuest(@PathVariable UUID guestId) {
        return guestService.remove(guestId);
    }
}
