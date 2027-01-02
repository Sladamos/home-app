package com.sladamos.sport.application.games;

import com.sladamos.sport.domain.games.lol.LolAccount;
import com.sladamos.sport.domain.games.lol.LolGame;
import com.sladamos.sport.domain.games.lol.LolParticipant;
import com.sladamos.sport.domain.games.lol.LolRank;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public record LolMatchReading(LolGame game, List<LolAccount> accounts, Map<String, List<LolRank>> ranks) {

    public LolMatchReading {
        accounts = List.copyOf(accounts);
        ranks = Map.copyOf(ranks);
    }

    public Optional<LolParticipant> own() {
        return game.participants().stream().filter(this::owned).findFirst();
    }

    public boolean owned(LolParticipant participant) {
        String riotId = participant.riotId().toLowerCase(Locale.ROOT);
        return accounts.stream()
                .anyMatch(account ->
                        account.riotId().value().toLowerCase(Locale.ROOT).equals(riotId));
    }

    public List<LolRank> ranksOf(String puuid) {
        return ranks.getOrDefault(puuid, List.of());
    }
}
