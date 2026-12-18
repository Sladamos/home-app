package com.sladamos.core.module.choice.application;

import java.util.List;

public record OfferedModules(List<OfferedModule> modules, boolean downloadableKnown) {}
