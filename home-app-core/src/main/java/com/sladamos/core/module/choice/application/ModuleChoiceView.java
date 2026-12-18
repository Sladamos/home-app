package com.sladamos.core.module.choice.application;

import java.util.List;

public record ModuleChoiceView(
        boolean available, boolean downloadableKnown, boolean restartNeeded, List<OfferedModule> modules) {}
