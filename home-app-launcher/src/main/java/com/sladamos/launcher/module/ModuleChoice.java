package com.sladamos.launcher.module;

import java.util.Optional;
import java.util.Set;

public record ModuleChoice(Optional<Set<String>> chosenIds) {

    public boolean isMade() {
        return chosenIds.isPresent();
    }

    public boolean includes(String moduleId) {
        return chosenIds.map(ids -> ids.contains(moduleId)).orElse(true);
    }
}
