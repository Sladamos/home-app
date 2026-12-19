package com.sladamos.organizer.api;

import com.sladamos.organizer.application.page.OrganizerNotePageTrashService;
import com.sladamos.organizer.application.page.TrashedNotePageView;
import com.sladamos.organizer.domain.page.NotePageId;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/organizer/note-page-trash", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Organizer note page trash")
public class OrganizerNotePageTrashController {

    private final OrganizerNotePageTrashService organizerNotePageTrashService;

    public OrganizerNotePageTrashController(OrganizerNotePageTrashService organizerNotePageTrashService) {
        this.organizerNotePageTrashService = organizerNotePageTrashService;
    }

    @GetMapping
    public List<TrashedNotePageView> organizerNotePageTrash() {
        return organizerNotePageTrashService.all();
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The page waits in the trash for 30 days with its subpages")
    public void putOrganizerNotePageInTrash(@PathVariable UUID id) {
        organizerNotePageTrashService.moveToTrash(new NotePageId(id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(
            responseCode = "204",
            description = "The page is back with its subpages, at the top of the tree when its parent is in the trash")
    public void restoreOrganizerNotePageFromTrash(@PathVariable UUID id) {
        organizerNotePageTrashService.restore(new NotePageId(id));
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "Pages from the trash do not exist any more")
    public void emptyOrganizerNotePageTrash() {
        organizerNotePageTrashService.empty();
    }
}
