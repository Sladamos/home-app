package com.sladamos.sport.domain.games.cs;

public record CsMultikills(int three, int four, int five) {

    public CsMultikills plus(CsMultikills other) {
        return new CsMultikills(three + other.three, four + other.four, five + other.five);
    }
}
