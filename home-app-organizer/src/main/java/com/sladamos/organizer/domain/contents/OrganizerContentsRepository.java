package com.sladamos.organizer.domain.contents;

public interface OrganizerContentsRepository {

    OrganizerContents current();

    void replace(OrganizerContents contents);
}
