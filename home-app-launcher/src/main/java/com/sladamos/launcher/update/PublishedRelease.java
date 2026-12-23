package com.sladamos.launcher.update;

import java.net.URI;
import java.time.Instant;
import java.util.Optional;

public record PublishedRelease(
        AppVersion version, URI page, ReleaseInstaller installer, Optional<URI> notes, Instant published) {}
