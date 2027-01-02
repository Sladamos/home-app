package com.sladamos.sport.domain.games.lol;

import java.util.List;

public interface LolProGameRepository {

    List<LolProGame> games();

    boolean knows(String gameId);

    void add(LolProGame game);
}
