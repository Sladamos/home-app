package com.sladamos.launcher.update;

import java.nio.file.Path;
import java.util.Locale;

public record UpdateNotesSettings(Path coreNotesFile, Locale locale, InstallationHistory installationHistory) {}
