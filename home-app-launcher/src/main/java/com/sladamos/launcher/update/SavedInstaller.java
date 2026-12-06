package com.sladamos.launcher.update;

import java.nio.file.Path;

public record SavedInstaller(AppVersion version, Path file) {}
