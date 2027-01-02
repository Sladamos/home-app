package com.sladamos.sport.infrastructure.games;

import com.sladamos.sport.domain.games.lol.LolQueue;
import com.sladamos.sport.domain.games.lol.LolRank;
import com.sladamos.sport.domain.games.lol.LolRankHistoryRepository;
import com.sladamos.sport.domain.games.lol.LolRankSnapshot;
import com.sladamos.sport.domain.games.lol.LolTier;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.ObjectMapper;

@Repository
public class LocalLolRankHistoryRepository implements LolRankHistoryRepository {

    private final LocalGameHistory<LolRankSnapshotDocument> history;

    public LocalLolRankHistoryRepository(GameWebProperties gameWebProperties, ObjectMapper objectMapper) {
        this.history = new LocalGameHistory<>(
                gameWebProperties.directory().resolve("lol-ranks.json"), objectMapper, LolRankSnapshotDocument.class);
    }

    @Override
    public List<LolRankSnapshot> rankSnapshots() {
        return history.documents().stream()
                .flatMap(document -> snapshotOf(document).stream())
                .toList();
    }

    @Override
    public void add(List<LolRankSnapshot> snapshots) {
        history.add(snapshots.stream().map(this::documentOf).toList());
    }

    private LolRankSnapshotDocument documentOf(LolRankSnapshot snapshot) {
        LolRank rank = snapshot.rank();
        return new LolRankSnapshotDocument(
                snapshot.puuid(),
                snapshot.at(),
                rank.queue().name(),
                rank.tier().name(),
                rank.division(),
                rank.points(),
                rank.wins(),
                rank.losses());
    }

    private Optional<LolRankSnapshot> snapshotOf(LolRankSnapshotDocument document) {
        Optional<LolQueue> queue = Stream.of(LolQueue.values())
                .filter(one -> one.name().equals(document.queue()))
                .findFirst();
        Optional<LolTier> tier = Stream.of(LolTier.values())
                .filter(one -> one.name().equals(document.tier()))
                .findFirst();
        if (queue.isEmpty() || tier.isEmpty()) {
            return Optional.empty();
        }
        LolRank rank = new LolRank(
                queue.get(), tier.get(), document.division(), document.points(), document.wins(), document.losses());
        return Optional.of(new LolRankSnapshot(document.puuid(), document.at(), rank));
    }
}
