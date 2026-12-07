package com.sladamos.launcher.update;

import java.util.List;

public record UpdateOfferView(PublishedRelease release, AppVersion installedVersion, List<String> notes) {

    private static final long MEGABYTE = 1024L * 1024L;

    public long installerMegabytes() {
        return Math.max(1, release.installer().size() / MEGABYTE);
    }
}
