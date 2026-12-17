package com.sladamos.organizer.application.backup;

import com.sladamos.organizer.domain.contents.OrganizerContents;
import java.time.Instant;

public record OrganizerBackup(Instant createdAt, OrganizerContents contents) {}
