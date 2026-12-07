package com.sladamos.launcher.update;

import java.util.List;

public record FreshUpdate(String name, AppVersion version, List<String> notes) {}
