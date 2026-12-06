package com.sladamos.launcher.update;

import com.sladamos.launcher.RunningApplication;
import java.util.Optional;

public class NoUpdates implements Updates {

    @Override
    public boolean available() {
        return false;
    }

    @Override
    public void offerWhenNewer(RunningApplication runningApplication) {}

    @Override
    public void checkOnRequest(RunningApplication runningApplication, UpdateNotice updateNotice) {}

    @Override
    public Optional<AppVersion> rollbackVersion() {
        return Optional.empty();
    }

    @Override
    public void rollBack() {}
}
