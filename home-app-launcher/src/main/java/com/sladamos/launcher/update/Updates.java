package com.sladamos.launcher.update;

import com.sladamos.launcher.RunningApplication;
import com.sladamos.launcher.module.ModulePackage;
import java.util.List;
import java.util.Optional;

public interface Updates {

    boolean available();

    void confirmStart();

    List<FreshUpdate> freshUpdates();

    InstallationOutcome lastInstallation();

    void offerWhenNewer(RunningApplication runningApplication);

    void checkOnRequest(RunningApplication runningApplication, UpdateNotice updateNotice);

    Optional<UpdateRollback> rollback();

    void rollBack();

    Optional<ModulePackage> stepBackFrom(ModulePackage brokenModule);
}
