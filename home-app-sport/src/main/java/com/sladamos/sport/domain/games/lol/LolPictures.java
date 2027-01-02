package com.sladamos.sport.domain.games.lol;

public interface LolPictures {

    String championOf(int championId);

    String splashOf(int championId);

    String championNameOf(int championId);

    String itemPicture(int item);

    String itemNameOf(int item);

    String spell(int spell);

    String rune(int rune);

    String runeNameOf(int rune);

    String shard(int shard);

    String profileIcon(int icon);

    String crest(LolTier tier);
}
