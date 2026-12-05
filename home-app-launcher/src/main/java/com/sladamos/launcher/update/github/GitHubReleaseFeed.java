package com.sladamos.launcher.update.github;

import com.sladamos.launcher.update.ReleaseSource;

public record GitHubReleaseFeed(ReleaseSource releaseSource, boolean withTestBuilds) {}
