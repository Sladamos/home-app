package com.sladamos.sport.domain.games.lol;

public interface LolPictures {

    String championOf(int championId);

    String splashOf(int championId);

    String championNameOf(int championId);

    String item(int item);

    String spell(int spell);

    String rune(int rune);

    String profileIcon(int icon);

    String crest(LolTier tier);
}
