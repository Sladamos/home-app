package com.sladamos.launcher.update;

import java.net.URI;

public record PublishedRelease(AppVersion version, URI page, ReleaseInstaller installer) {}
