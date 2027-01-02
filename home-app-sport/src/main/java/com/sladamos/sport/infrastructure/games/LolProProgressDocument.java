package com.sladamos.sport.infrastructure.games;

import java.time.Instant;
import java.util.List;

public record LolProProgressDocument(List<LadderDocument> ladders, List<PendingDocument> pending, int playersRead) {

    public record LadderDocument(String server, List<String> puuids, Instant readAt) {}

    public record PendingDocument(String server, String gameId) {}
}
