package com.sladamos.core.module.choice.application;

import com.sladamos.core.ModuleNames;

public record OfferedModule(
        String id,
        ModuleNames names,
        String version,
        String requiredCore,
        boolean installed,
        long downloadBytes,
        boolean chosen,
        boolean available) {}
