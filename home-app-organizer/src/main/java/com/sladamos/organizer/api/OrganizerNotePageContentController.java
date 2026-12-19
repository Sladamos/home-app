package com.sladamos.organizer.api;

import com.sladamos.organizer.api.request.PutNotePageContentRequest;
import com.sladamos.organizer.application.page.NotePageContentView;
import com.sladamos.organizer.application.page.NotePageRevisionView;
import com.sladamos.organizer.application.page.OrganizerNotePageContentService;
import com.sladamos.organizer.application.page.WriteNotePageCommand;
import com.sladamos.organizer.domain.page.NotePageId;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/organizer/note-pages/{id}/content", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Organizer note page contents")
public class OrganizerNotePageContentController {

    private final OrganizerNotePageContentService organizerNotePageContentService;
    private final OrganizerNotePageRequestMapper organizerNotePageRequestMapper;

    public OrganizerNotePageContentController(
            OrganizerNotePageContentService organizerNotePageContentService,
            OrganizerNotePageRequestMapper organizerNotePageRequestMapper) {
        this.organizerNotePageContentService = organizerNotePageContentService;
        this.organizerNotePageRequestMapper = organizerNotePageRequestMapper;
    }

    @GetMapping
    public NotePageContentView organizerNotePageContent(@PathVariable UUID id) {
        return organizerNotePageContentService.content(new NotePageId(id));
    }

    @PutMapping
    @ApiResponse(responseCode = "200", description = "Written; refused when the page changed after the given revision")
    public NotePageRevisionView putOrganizerNotePageContent(
            @PathVariable UUID id, @RequestBody PutNotePageContentRequest request) {
        NotePageId pageId = new NotePageId(id);
        WriteNotePageCommand command = organizerNotePageRequestMapper.writeNotePageCommand(pageId, request);
        return organizerNotePageContentService.write(command);
    }
}
