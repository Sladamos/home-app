package com.sladamos.launcher;

import com.sladamos.launcher.module.ModulePackage;
import java.util.List;

public interface ModuleStarter {

    RunningApplication start(List<ModulePackage> modulePackages);
}
