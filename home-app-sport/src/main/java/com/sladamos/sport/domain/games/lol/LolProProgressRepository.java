package com.sladamos.sport.domain.games.lol;

public interface LolProProgressRepository {

    LolProProgress progress();

    void save(LolProProgress progress);
}
