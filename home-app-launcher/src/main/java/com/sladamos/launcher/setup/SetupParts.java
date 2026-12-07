package com.sladamos.launcher.setup;

import com.sladamos.launcher.module.choice.ModuleChoiceService;
import java.util.Optional;

public record SetupParts(
        ConfigFiles configFiles, CloudCheck cloudCheck, Optional<ModuleChoiceService> moduleChoiceService) {}
