package com.sladamos.organizer.api;

import com.sladamos.organizer.api.request.PutStickyNoteRequest;
import com.sladamos.organizer.application.PutOutcome;
import com.sladamos.organizer.application.note.OrganizerStickyNoteService;
import com.sladamos.organizer.application.note.PutStickyNoteCommand;
import com.sladamos.organizer.application.note.StickyNoteView;
import com.sladamos.organizer.domain.note.StickyNoteId;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/organizer/sticky-notes", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Organizer sticky notes")
public class OrganizerStickyNoteController {

    private final OrganizerStickyNoteService organizerStickyNoteService;
    private final OrganizerStickyNoteRequestMapper organizerStickyNoteRequestMapper;

    public OrganizerStickyNoteController(
            OrganizerStickyNoteService organizerStickyNoteService,
            OrganizerStickyNoteRequestMapper organizerStickyNoteRequestMapper) {
        this.organizerStickyNoteService = organizerStickyNoteService;
        this.organizerStickyNoteRequestMapper = organizerStickyNoteRequestMapper;
    }

    @GetMapping
    public List<StickyNoteView> organizerStickyNotes() {
        return organizerStickyNoteService.all();
    }

    @PutMapping("/{id}")
    @ApiResponse(responseCode = "201", description = "Note added in front of the others")
    @ApiResponse(responseCode = "200", description = "Words and colour replaced")
    public ResponseEntity<StickyNoteView> putOrganizerStickyNote(
            @PathVariable UUID id, @RequestBody PutStickyNoteRequest request) {
        StickyNoteId noteId = new StickyNoteId(id);
        PutStickyNoteCommand command = organizerStickyNoteRequestMapper.putStickyNoteCommand(noteId, request);
        PutOutcome outcome = organizerStickyNoteService.put(command);
        StickyNoteView view = organizerStickyNoteService.stickyNote(noteId);
        HttpStatus status = outcome == PutOutcome.CREATED ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(view);
    }
}
