package com.sladamos.launcher.update;

import java.nio.file.Path;
import java.util.Optional;

public record UpdateInstallers(Path wanted, Optional<Path> kept) {}
