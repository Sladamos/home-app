package com.sladamos.sport.domain.games.lol;

public enum LolTier {
    IRON,
    BRONZE,
    SILVER,
    GOLD,
    PLATINUM,
    EMERALD,
    DIAMOND,
    MASTER,
    GRANDMASTER,
    CHALLENGER;

    public boolean divided() {
        return ordinal() < MASTER.ordinal();
    }
}
