package com.sladamos.sport.domain.games;

public interface GameKeyRepository {

    GameKeys keys();

    void save(GameKeys keys);
}
