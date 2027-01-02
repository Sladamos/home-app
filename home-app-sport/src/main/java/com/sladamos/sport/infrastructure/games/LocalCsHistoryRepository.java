package com.sladamos.sport.infrastructure.games;

import com.sladamos.sport.domain.games.cs.CsHistoryRepository;
import com.sladamos.sport.domain.games.cs.CsSnapshot;
import java.util.List;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.ObjectMapper;

@Repository
public class LocalCsHistoryRepository implements CsHistoryRepository {

    private final LocalGameHistory<CsSnapshotDocument> history;

    public LocalCsHistoryRepository(GameWebProperties gameWebProperties, ObjectMapper objectMapper) {
        this.history = new LocalGameHistory<>(
                gameWebProperties.directory().resolve("cs-history.json"), objectMapper, CsSnapshotDocument.class);
    }

    @Override
    public List<CsSnapshot> csSnapshots() {
        return history.documents().stream()
                .map(document -> new CsSnapshot(document.at(), document.kills(), document.deaths()))
                .toList();
    }

    @Override
    public void add(CsSnapshot snapshot) {
        history.add(List.of(new CsSnapshotDocument(snapshot.at(), snapshot.kills(), snapshot.deaths())));
    }
}
