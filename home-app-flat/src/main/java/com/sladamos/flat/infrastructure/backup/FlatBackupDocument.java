package com.sladamos.flat.infrastructure.backup;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record FlatBackupDocument(String module, Instant createdAt, Map<String, List<Map<String, String>>> tables) {}
