package com.sladamos.launcher.update;

import java.nio.file.Path;
import java.util.Locale;

public record UpdateMemory(
        DismissedUpdates dismissedUpdates,
        SeenVersions seenVersions,
        ReleaseNotesSource releaseNotesSource,
        Path coreNotesFile,
        Locale locale) {}
