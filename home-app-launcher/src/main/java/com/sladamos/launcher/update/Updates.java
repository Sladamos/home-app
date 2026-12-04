package com.sladamos.launcher.update;

import com.sladamos.launcher.RunningApplication;

public interface Updates {

    boolean available();

    void offerWhenNewer(RunningApplication runningApplication);

    void checkOnRequest(RunningApplication runningApplication, UpdateNotice updateNotice);
}
