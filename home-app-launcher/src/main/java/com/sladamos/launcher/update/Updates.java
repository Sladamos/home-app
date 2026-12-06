package com.sladamos.launcher.update;

import com.sladamos.launcher.RunningApplication;
import java.util.Optional;

public interface Updates {

    boolean available();

    void offerWhenNewer(RunningApplication runningApplication);

    void checkOnRequest(RunningApplication runningApplication, UpdateNotice updateNotice);

    Optional<AppVersion> rollbackVersion();

    void rollBack();
}
