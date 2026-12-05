package com.sladamos.launcher.update;

import java.net.URI;

public record ReleaseFeed(URI releases, boolean withTestBuilds) {}
