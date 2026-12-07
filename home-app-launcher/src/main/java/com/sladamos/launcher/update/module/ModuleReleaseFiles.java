package com.sladamos.launcher.update.module;

import java.net.URI;
import java.util.Optional;

public record ModuleReleaseFiles(URI signature, Optional<URI> notes, Optional<URI> description) {}
