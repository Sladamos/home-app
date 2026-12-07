package com.sladamos.launcher;

import com.sladamos.launcher.module.ModulePackage;
import java.util.List;

public record StartSettings(List<String> arguments, HomeAppFolder homeAppFolder, List<ModulePackage> modulePackages) {}
