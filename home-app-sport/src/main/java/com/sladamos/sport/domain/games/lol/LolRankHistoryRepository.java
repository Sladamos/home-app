package com.sladamos.sport.domain.games.lol;

import java.util.List;

public interface LolRankHistoryRepository {

    List<LolRankSnapshot> rankSnapshots();

    void add(List<LolRankSnapshot> snapshots);
}
