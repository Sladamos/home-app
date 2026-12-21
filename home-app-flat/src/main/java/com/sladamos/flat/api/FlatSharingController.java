package com.sladamos.flat.api;

import com.sladamos.flat.api.request.PutFlatConnectionRequest;
import com.sladamos.flat.api.request.PutFlatInvitationRequest;
import com.sladamos.flat.application.sharing.ConnectCommand;
import com.sladamos.flat.application.sharing.FlatInvitationView;
import com.sladamos.flat.application.sharing.FlatSharingService;
import com.sladamos.flat.application.sharing.FlatSharingView;
import com.sladamos.flat.domain.person.PersonName;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/flat/sharing", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Flat sharing")
public class FlatSharingController {

    private final FlatSharingService flatSharingService;

    public FlatSharingController(FlatSharingService flatSharingService) {
        this.flatSharingService = flatSharingService;
    }

    @GetMapping
    public FlatSharingView flatSharing() {
        return flatSharingService.current();
    }

    @PutMapping("/invitation")
    @ApiResponse(responseCode = "200", description = "A code for the other computer; an earlier one stops working")
    public FlatInvitationView inviteToFlats(@RequestBody PutFlatInvitationRequest request) {
        PersonName name = new PersonName(request.name());
        return flatSharingService.invite(name);
    }

    @DeleteMapping("/invitation")
    public FlatSharingView takeFlatInvitationBack() {
        return flatSharingService.takeInvitationBack();
    }

    @PutMapping("/connection")
    @ApiResponse(responseCode = "200", description = "Flats of the other computer are used from now on")
    @ApiResponse(responseCode = "422", description = "The code does not work; own flats are still used")
    public FlatSharingView connectToFlats(@RequestBody PutFlatConnectionRequest request) {
        PersonName name = new PersonName(request.name());
        return flatSharingService.connect(new ConnectCommand(request.code(), name));
    }

    @DeleteMapping("/connection")
    public FlatSharingView disconnectFromFlats() {
        return flatSharingService.disconnect();
    }
}
