package com.sladamos.launcher.update;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AppVersionReader {

    private static final Pattern VERSION = Pattern.compile("^v?(\\d{1,5})\\.(\\d{1,5})\\.(\\d{1,5})$");

    public Optional<AppVersion> read(String text) {
        Matcher version = VERSION.matcher(text.strip());
        if (!version.matches()) {
            return Optional.empty();
        }
        int major = Integer.parseInt(version.group(1));
        int minor = Integer.parseInt(version.group(2));
        int patch = Integer.parseInt(version.group(3));
        return Optional.of(new AppVersion(major, minor, patch));
    }
}
