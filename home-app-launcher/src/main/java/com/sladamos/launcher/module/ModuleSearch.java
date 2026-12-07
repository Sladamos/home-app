package com.sladamos.launcher.module;

import java.nio.file.Path;

public record ModuleSearch(String application, String coreVersion, Path downloadedModules) {}
