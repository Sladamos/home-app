package com.sladamos.sport.domain.games.lol;

public enum LolQueue {
    SOLO,
    FLEX,
    ARAM,
    NORMAL,
    ARENA,
    OTHER;

    public boolean ranked() {
        return this == SOLO || this == FLEX;
    }
}
