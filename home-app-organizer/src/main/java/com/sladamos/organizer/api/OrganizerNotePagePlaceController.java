package com.sladamos.organizer.api;

import com.sladamos.organizer.api.request.PutNotePagePlaceRequest;
import com.sladamos.organizer.application.page.MoveNotePageCommand;
import com.sladamos.organizer.application.page.OrganizerNotePageService;
import com.sladamos.organizer.domain.page.NotePageId;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/organizer/note-pages/{id}/place", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Organizer note page places")
public class OrganizerNotePagePlaceController {

    private final OrganizerNotePageService organizerNotePageService;
    private final OrganizerNotePageRequestMapper organizerNotePageRequestMapper;

    public OrganizerNotePagePlaceController(
            OrganizerNotePageService organizerNotePageService,
            OrganizerNotePageRequestMapper organizerNotePageRequestMapper) {
        this.organizerNotePageService = organizerNotePageService;
        this.organizerNotePageRequestMapper = organizerNotePageRequestMapper;
    }

    @PutMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The page stands there together with its subpages")
    public void putOrganizerNotePagePlace(@PathVariable UUID id, @RequestBody PutNotePagePlaceRequest request) {
        NotePageId pageId = new NotePageId(id);
        MoveNotePageCommand command = organizerNotePageRequestMapper.moveNotePageCommand(pageId, request);
        organizerNotePageService.move(command);
    }
}
