package com.sladamos.launcher.update.module;

import com.sladamos.launcher.update.InstallerDownload;
import com.sladamos.launcher.update.SmallDownload;

public record ModuleSources(InstallerDownload installerDownload, SmallDownload smallDownload) {}
