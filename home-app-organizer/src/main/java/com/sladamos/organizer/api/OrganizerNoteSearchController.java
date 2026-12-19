package com.sladamos.organizer.api;

import com.sladamos.organizer.application.page.FoundNotePageView;
import com.sladamos.organizer.application.page.OrganizerNotePageContentService;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/organizer/note-search", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Organizer note search")
public class OrganizerNoteSearchController {

    private final OrganizerNotePageContentService organizerNotePageContentService;

    public OrganizerNoteSearchController(OrganizerNotePageContentService organizerNotePageContentService) {
        this.organizerNotePageContentService = organizerNotePageContentService;
    }

    @GetMapping
    @ApiResponse(responseCode = "200", description = "Pages with these words, those with a matching title first")
    public List<FoundNotePageView> organizerNoteSearch(@RequestParam String text) {
        return organizerNotePageContentService.search(text);
    }
}
