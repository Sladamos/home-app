package com.sladamos.launcher.update;

public record UpdateMemory(
        DismissedUpdates dismissedUpdates,
        SeenVersions seenVersions,
        ReleaseNotesSource releaseNotesSource,
        UpdateNotesSettings notesSettings,
        ReleaseWave releaseWave) {}
