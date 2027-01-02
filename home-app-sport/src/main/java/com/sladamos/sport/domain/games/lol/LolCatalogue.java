package com.sladamos.sport.domain.games.lol;

import java.util.Optional;

public interface LolCatalogue {

    Optional<LolItem> item(int item);

    double magicShareOf(int championId);
}
