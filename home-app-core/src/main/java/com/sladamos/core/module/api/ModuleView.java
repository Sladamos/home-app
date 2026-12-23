package com.sladamos.core.module.api;

import com.sladamos.core.ModuleNames;

public record ModuleView(String id, String path, String icon, String accent, ModuleNames names) {}
