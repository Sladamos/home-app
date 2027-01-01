package com.sladamos.sport.domain.games.lol;

public record LolLine(int kills, int deaths, int assists, int minions, int damage, int vision) {

    public double ratio() {
        return (kills + assists) / (double) Math.max(1, deaths);
    }
}
