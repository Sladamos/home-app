package com.sladamos.sport.application.backup;

import com.sladamos.sport.domain.contents.SportContents;
import java.time.Instant;

public record SportBackup(Instant createdAt, SportContents contents) {}
