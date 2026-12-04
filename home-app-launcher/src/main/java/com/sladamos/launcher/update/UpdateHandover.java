package com.sladamos.launcher.update;

import java.nio.file.Path;

public record UpdateHandover(long processId, Path installer, Path application) {}
