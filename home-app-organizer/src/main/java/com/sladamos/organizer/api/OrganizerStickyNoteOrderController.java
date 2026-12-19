package com.sladamos.organizer.api;

import com.sladamos.organizer.api.request.PutStickyNoteOrderRequest;
import com.sladamos.organizer.application.note.OrganizerStickyNoteService;
import com.sladamos.organizer.domain.note.StickyNoteOrder;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/organizer/sticky-note-order", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Organizer sticky note order")
public class OrganizerStickyNoteOrderController {

    private final OrganizerStickyNoteService organizerStickyNoteService;
    private final OrganizerStickyNoteRequestMapper organizerStickyNoteRequestMapper;

    public OrganizerStickyNoteOrderController(
            OrganizerStickyNoteService organizerStickyNoteService,
            OrganizerStickyNoteRequestMapper organizerStickyNoteRequestMapper) {
        this.organizerStickyNoteService = organizerStickyNoteService;
        this.organizerStickyNoteRequestMapper = organizerStickyNoteRequestMapper;
    }

    @PutMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "Notes hang in the given order, after those it does not name")
    public void putOrganizerStickyNoteOrder(@RequestBody PutStickyNoteOrderRequest request) {
        StickyNoteOrder order = organizerStickyNoteRequestMapper.stickyNoteOrder(request);
        organizerStickyNoteService.order(order);
    }
}
