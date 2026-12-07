package com.sladamos.launcher.update;

import java.util.List;

public record BundleOfferView(List<FreshUpdate> parts, long totalBytes, boolean withCore) {

    private static final long MEGABYTE = 1024L * 1024L;

    public long megabytes() {
        return Math.max(1, totalBytes / MEGABYTE);
    }
}
