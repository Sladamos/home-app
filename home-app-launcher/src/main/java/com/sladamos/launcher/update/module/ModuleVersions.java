package com.sladamos.launcher.update.module;

import com.sladamos.launcher.module.ModulePackage;
import java.util.List;

public record ModuleVersions(List<ModulePackage> loaded, List<ModulePackage> available) {}
