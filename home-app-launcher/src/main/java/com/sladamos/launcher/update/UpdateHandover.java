package com.sladamos.launcher.update;

import java.nio.file.Path;

public record UpdateHandover(HomeAppProcess process, UpdateInstallers installers, Path application) {}
