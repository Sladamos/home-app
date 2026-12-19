package com.sladamos.organizer.api;

import com.sladamos.organizer.api.request.PutNotePageRequest;
import com.sladamos.organizer.application.PutOutcome;
import com.sladamos.organizer.application.page.AddNotePageCommand;
import com.sladamos.organizer.application.page.NotePageView;
import com.sladamos.organizer.application.page.OrganizerNotePageService;
import com.sladamos.organizer.domain.page.NotePageId;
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
@RequestMapping(path = "/api/organizer/note-pages", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Organizer note pages")
public class OrganizerNotePageController {

    private final OrganizerNotePageService organizerNotePageService;
    private final OrganizerNotePageRequestMapper organizerNotePageRequestMapper;

    public OrganizerNotePageController(
            OrganizerNotePageService organizerNotePageService,
            OrganizerNotePageRequestMapper organizerNotePageRequestMapper) {
        this.organizerNotePageService = organizerNotePageService;
        this.organizerNotePageRequestMapper = organizerNotePageRequestMapper;
    }

    @GetMapping
    public List<NotePageView> organizerNotePages() {
        return organizerNotePageService.all();
    }

    @PutMapping("/{id}")
    @ApiResponse(responseCode = "201", description = "An empty page added as the last one in its parent")
    @ApiResponse(responseCode = "200", description = "This page was added before; nothing changed")
    public ResponseEntity<Void> putOrganizerNotePage(@PathVariable UUID id, @RequestBody PutNotePageRequest request) {
        NotePageId pageId = new NotePageId(id);
        AddNotePageCommand command = organizerNotePageRequestMapper.addNotePageCommand(pageId, request);
        PutOutcome outcome = organizerNotePageService.add(command);
        HttpStatus status = outcome == PutOutcome.CREATED ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).build();
    }
}
