package com.sladamos.launcher.update;

import java.util.Comparator;

public record AppVersion(int major, int minor, int patch) implements Comparable<AppVersion> {

    private static final Comparator<AppVersion> ORDER = Comparator.comparingInt(AppVersion::major)
            .thenComparingInt(AppVersion::minor)
            .thenComparingInt(AppVersion::patch);

    @Override
    public int compareTo(AppVersion other) {
        return ORDER.compare(this, other);
    }

    public boolean isNewerThan(AppVersion other) {
        return compareTo(other) > 0;
    }

    public boolean isTestBuild() {
        return major == 0;
    }

    public String text() {
        return major + "." + minor + "." + patch;
    }
}
