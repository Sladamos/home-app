package com.sladamos.sport.application.games;

import com.sladamos.sport.domain.games.lol.LolBuild;
import com.sladamos.sport.domain.games.lol.LolBuildAdvice;
import com.sladamos.sport.domain.games.lol.LolBuildCheck;
import com.sladamos.sport.domain.games.lol.LolOptionalItem;
import com.sladamos.sport.domain.games.lol.LolPictures;
import com.sladamos.sport.domain.games.lol.LolRuneChoice;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class LolBuildViewMapper {

    private static final List<String> SKILL_KEYS = List.of("", "Q", "W", "E", "R");

    private final LolPictures lolPictures;

    public LolBuildViewMapper(LolPictures lolPictures) {
        this.lolPictures = lolPictures;
    }

    public LolBuildAdviceView adviceOf(LolBuildReading reading) {
        LolBuildAdvice advice = reading.advice();
        return new LolBuildAdviceView(
                advice.patch(),
                advice.olderPatch(),
                advice.games(),
                advice.rivalGames(),
                reading.matchup().position(),
                pickOf(reading.matchup().championId()),
                reading.matchup().laneRival().map(this::pickOf).orElse(null),
                advice.builds().stream().map(this::buildOf).toList(),
                advice.startItems().stream().map(this::itemOf).toList(),
                advice.defensive().stream().map(this::optionalOf).toList(),
                advice.offensive().stream().map(this::optionalOf).toList(),
                advice.runes().stream().map(this::runesOf).toList(),
                advice.spells().stream()
                        .map(spell -> new LolRuneView(spell, "", lolPictures.spell(spell)))
                        .toList(),
                advice.skills()
                        .map(plan -> plan.maxOrder().stream().map(this::skillOf).toList())
                        .orElse(List.of()),
                advice.skills()
                        .map(plan ->
                                plan.firstLevels().stream().map(this::skillOf).toList())
                        .orElse(List.of()),
                reading.check().map(this::checkOf).orElse(null));
    }

    private LolBuildView buildOf(LolBuild build) {
        return new LolBuildView(
                build.items().stream().map(this::itemOf).toList(),
                build.boots().map(this::itemOf).orElse(null),
                build.games(),
                build.winShare());
    }

    private LolOptionalItemView optionalOf(LolOptionalItem optional) {
        return new LolOptionalItemView(
                itemOf(optional.item()),
                optional.share(),
                optional.fits(),
                optional.against().map(this::pickOf).orElse(null),
                optional.againstShare());
    }

    private LolRunePageView runesOf(LolRuneChoice choice) {
        return new LolRunePageView(
                runeOf(choice.page().primaryStyle()),
                choice.page().primary().stream().map(this::runeOf).toList(),
                runeOf(choice.page().subStyle()),
                choice.page().sub().stream().map(this::runeOf).toList(),
                choice.page().shards().stream()
                        .map(shard -> new LolRuneView(shard, "", lolPictures.shard(shard)))
                        .toList(),
                choice.games(),
                choice.winShare());
    }

    private LolBuildCheckView checkOf(LolBuildCheck check) {
        return new LolBuildCheckView(
                check.items().stream()
                        .map(item -> new LolCheckedItemView(itemOf(item.item()), item.fits()))
                        .toList(),
                check.missed().stream().map(this::optionalOf).toList());
    }

    private LolItemView itemOf(int item) {
        return new LolItemView(item, lolPictures.itemNameOf(item), lolPictures.itemPicture(item));
    }

    private LolRuneView runeOf(int rune) {
        return new LolRuneView(rune, lolPictures.runeNameOf(rune), lolPictures.rune(rune));
    }

    private LolPickView pickOf(int championId) {
        return new LolPickView(championId, lolPictures.championNameOf(championId), lolPictures.championOf(championId));
    }

    private String skillOf(int slot) {
        return slot > 0 && slot < SKILL_KEYS.size() ? SKILL_KEYS.get(slot) : "";
    }
}
