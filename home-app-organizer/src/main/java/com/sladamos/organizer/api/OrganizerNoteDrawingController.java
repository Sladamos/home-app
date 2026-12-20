package com.sladamos.organizer.api;

import com.sladamos.organizer.api.request.PutNoteDrawingRequest;
import com.sladamos.organizer.application.PutOutcome;
import com.sladamos.organizer.application.page.AddNoteDrawingCommand;
import com.sladamos.organizer.application.page.NoteDrawingView;
import com.sladamos.organizer.application.page.NoteDrawingViewMapper;
import com.sladamos.organizer.application.page.OrganizerNoteDrawingService;
import com.sladamos.organizer.domain.page.NoteDrawingContent;
import com.sladamos.organizer.domain.page.NoteDrawingId;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Duration;
import java.util.UUID;
import org.springframework.http.CacheControl;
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
@RequestMapping(path = "/api/organizer/note-drawings/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Organizer note drawings")
public class OrganizerNoteDrawingController {

    private static final CacheControl KEEP_FOR_A_YEAR =
            CacheControl.maxAge(Duration.ofDays(365)).cachePrivate().immutable();

    private final OrganizerNoteDrawingService organizerNoteDrawingService;
    private final OrganizerNoteDrawingRequestMapper organizerNoteDrawingRequestMapper;
    private final NoteDrawingViewMapper noteDrawingViewMapper;

    public OrganizerNoteDrawingController(
            OrganizerNoteDrawingService organizerNoteDrawingService,
            OrganizerNoteDrawingRequestMapper organizerNoteDrawingRequestMapper,
            NoteDrawingViewMapper noteDrawingViewMapper) {
        this.organizerNoteDrawingService = organizerNoteDrawingService;
        this.organizerNoteDrawingRequestMapper = organizerNoteDrawingRequestMapper;
        this.noteDrawingViewMapper = noteDrawingViewMapper;
    }

    @GetMapping
    @ApiResponse(responseCode = "200", description = "The drawing; a changed drawing has another id")
    public ResponseEntity<NoteDrawingView> organizerNoteDrawing(@PathVariable UUID id) {
        NoteDrawingContent content = organizerNoteDrawingService.drawing(new NoteDrawingId(id));
        NoteDrawingView view = noteDrawingViewMapper.viewOf(content);
        return ResponseEntity.ok().cacheControl(KEEP_FOR_A_YEAR).body(view);
    }

    @PutMapping
    @ApiResponse(responseCode = "201", description = "The drawing waits to be used in a page")
    @ApiResponse(responseCode = "200", description = "This drawing was stored before; nothing changed")
    public ResponseEntity<Void> putOrganizerNoteDrawing(
            @PathVariable UUID id, @RequestBody PutNoteDrawingRequest request) {
        AddNoteDrawingCommand command =
                organizerNoteDrawingRequestMapper.addNoteDrawingCommand(new NoteDrawingId(id), request);
        PutOutcome outcome = organizerNoteDrawingService.put(command);
        HttpStatus status = outcome == PutOutcome.CREATED ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).build();
    }
}
