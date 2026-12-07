package com.sladamos.launcher.update.module;

import java.util.List;

public interface ModuleReleaseCatalog {

    List<ModuleRelease> newestReleases(List<String> moduleIds);
}
