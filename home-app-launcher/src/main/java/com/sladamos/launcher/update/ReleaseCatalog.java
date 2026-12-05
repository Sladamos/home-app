package com.sladamos.launcher.update;

import java.util.Optional;

public interface ReleaseCatalog {

    Optional<PublishedRelease> newestRelease();
}
