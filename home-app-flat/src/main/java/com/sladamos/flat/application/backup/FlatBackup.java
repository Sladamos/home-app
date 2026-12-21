package com.sladamos.flat.application.backup;

import java.time.Instant;

public record FlatBackup(Instant createdAt, FlatContents contents, FlatPhotoFiles photos) {}
