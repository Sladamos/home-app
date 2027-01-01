package com.sladamos.sport.domain.games.cs;

import java.util.List;

public interface CsHistoryRepository {

    List<CsSnapshot> snapshots();

    void add(CsSnapshot snapshot);
}
