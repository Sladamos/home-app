package com.sladamos.launcher.update;

import com.sladamos.launcher.RunningApplication;
import com.sladamos.launcher.module.ModulePackage;
import java.util.List;
import java.util.Optional;

public class NoUpdates implements Updates {

    @Override
    public boolean available() {
        return false;
    }

    @Override
    public void confirmStart() {}

    @Override
    public InstallationOutcome lastInstallation() {
        return InstallationOutcome.NONE;
    }

    @Override
    public List<FreshUpdate> freshUpdates() {
        return List.of();
    }

    @Override
    public void offerWhenNewer(RunningApplication runningApplication) {}

    @Override
    public void checkOnRequest(RunningApplication runningApplication, UpdateNotice updateNotice) {}

    @Override
    public Optional<UpdateRollback> rollback() {
        return Optional.empty();
    }

    @Override
    public void rollBack() {}

    @Override
    public Optional<ModulePackage> stepBackFrom(ModulePackage brokenModule) {
        return Optional.empty();
    }
}
