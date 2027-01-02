package com.sladamos.sport.domain.games.cs;

import java.util.List;

public interface CsHistoryRepository {

    List<CsSnapshot> csSnapshots();

    void add(CsSnapshot snapshot);
}
