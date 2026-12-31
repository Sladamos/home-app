package com.sladamos.core.guest.infrastructure;

import java.nio.file.Path;
import tools.jackson.databind.json.JsonMapper;

public record HostCodeFolder(Path path, JsonMapper jsonMapper) {}
