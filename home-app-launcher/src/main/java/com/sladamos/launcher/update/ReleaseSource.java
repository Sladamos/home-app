package com.sladamos.launcher.update;

import java.net.URI;

public record ReleaseSource(URI releases, String tagPrefix) {}
