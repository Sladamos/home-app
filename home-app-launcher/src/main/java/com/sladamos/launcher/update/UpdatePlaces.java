package com.sladamos.launcher.update;

import java.nio.file.Path;

public record UpdatePlaces(Path updatesFolder, Path installedApplication) {}
