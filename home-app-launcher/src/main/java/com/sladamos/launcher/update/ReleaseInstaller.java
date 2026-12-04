package com.sladamos.launcher.update;

import java.net.URI;

public record ReleaseInstaller(String name, URI download, long size, String sha256) {}
