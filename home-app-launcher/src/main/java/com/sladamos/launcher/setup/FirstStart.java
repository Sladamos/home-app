package com.sladamos.launcher.setup;

import com.sladamos.launcher.HomeAppFolder;
import java.nio.file.Files;

public class FirstStart {

    private final HomeAppFolder homeAppFolder;

    public FirstStart(HomeAppFolder homeAppFolder) {
        this.homeAppFolder = homeAppFolder;
    }

    public boolean needsSetup() {
        return !Files.exists(homeAppFolder.configFolder()) && !Files.exists(homeAppFolder.dataFolder());
    }
}
