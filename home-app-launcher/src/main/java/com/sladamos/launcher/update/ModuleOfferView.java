package com.sladamos.launcher.update;

import java.util.List;

public record ModuleOfferView(String name, AppVersion version, long packageBytes, List<String> notes) {

    private static final long MEGABYTE = 1024L * 1024L;

    public long packageMegabytes() {
        return Math.max(1, packageBytes / MEGABYTE);
    }
}
