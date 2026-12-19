package com.sladamos.organizer.api;

import com.sladamos.organizer.application.page.OrganizerNotePageService;
import com.sladamos.organizer.domain.page.NotePageId;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/organizer/note-pages/{id}/pin", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Organizer pinned note pages")
public class OrganizerNotePagePinController {

    private final OrganizerNotePageService organizerNotePageService;

    public OrganizerNotePagePinController(OrganizerNotePageService organizerNotePageService) {
        this.organizerNotePageService = organizerNotePageService;
    }

    @PutMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The page is pinned")
    public void putOrganizerNotePagePin(@PathVariable UUID id) {
        organizerNotePageService.pin(new NotePageId(id));
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The page is not pinned any more")
    public void removeOrganizerNotePagePin(@PathVariable UUID id) {
        organizerNotePageService.unpin(new NotePageId(id));
    }
}
