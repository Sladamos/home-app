package com.sladamos.organizer.domain.page;

import com.sladamos.organizer.domain.exception.OrganizerRuleViolationException;

public record NotePageContent(NotePageId pageId, NotePageDocument document, long revision) {

    public NotePageContent changed(NotePageDocument newDocument, long seenRevision) {
        if (seenRevision != revision) {
            throw new OrganizerRuleViolationException("organizer.page.changedElsewhere");
        }
        return new NotePageContent(pageId, newDocument, revision + 1);
    }
}
