package com.sladamos.organizer.api;

import com.sladamos.organizer.application.note.OrganizerStickyNoteTrashService;
import com.sladamos.organizer.application.note.TrashedStickyNoteView;
import com.sladamos.organizer.domain.note.StickyNoteId;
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
@RequestMapping(path = "/api/organizer/sticky-note-trash", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Organizer sticky note trash")
public class OrganizerStickyNoteTrashController {

    private final OrganizerStickyNoteTrashService organizerStickyNoteTrashService;

    public OrganizerStickyNoteTrashController(OrganizerStickyNoteTrashService organizerStickyNoteTrashService) {
        this.organizerStickyNoteTrashService = organizerStickyNoteTrashService;
    }

    @GetMapping
    public List<TrashedStickyNoteView> organizerStickyNoteTrash() {
        return organizerStickyNoteTrashService.all();
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The note waits in the trash for 30 days")
    public void putOrganizerStickyNoteInTrash(@PathVariable UUID id) {
        StickyNoteId noteId = new StickyNoteId(id);
        organizerStickyNoteTrashService.moveToTrash(noteId);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The note is back in its place")
    public void restoreOrganizerStickyNoteFromTrash(@PathVariable UUID id) {
        StickyNoteId noteId = new StickyNoteId(id);
        organizerStickyNoteTrashService.restore(noteId);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "Notes from the trash do not exist any more")
    public void emptyOrganizerStickyNoteTrash() {
        organizerStickyNoteTrashService.empty();
    }
}
