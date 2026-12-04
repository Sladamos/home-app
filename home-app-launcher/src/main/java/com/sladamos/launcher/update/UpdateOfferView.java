package com.sladamos.launcher.update;

public record UpdateOfferView(PublishedRelease release, AppVersion installedVersion) {

    private static final long MEGABYTE = 1024L * 1024L;

    public long installerMegabytes() {
        return Math.max(1, release.installer().size() / MEGABYTE);
    }
}
