package com.sladamos.sport.application.games;

import com.sladamos.sport.domain.games.GameKey;
import com.sladamos.sport.domain.games.GameKeyRepository;
import com.sladamos.sport.domain.games.cs.CsScoutRepository;
import com.sladamos.sport.domain.games.cs.CsScoutedPlayer;
import com.sladamos.sport.domain.games.cs.CsScouting;
import com.sladamos.sport.domain.games.cs.LeetifyPlayer;
import com.sladamos.sport.domain.games.cs.LeetifyProfile;
import com.sladamos.sport.domain.games.cs.SteamId;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service
public class SportCsScoutService {

    private static final int LOBBIES_FROM_LEVEL = 8;

    private final GameKeyRepository gameKeyRepository;
    private final CsScoutRepository csScoutRepository;
    private final LeetifyPlayer leetifyPlayer;
    private final Clock clock;

    public SportCsScoutService(
            GameKeyRepository gameKeyRepository,
            CsScoutRepository csScoutRepository,
            LeetifyPlayer leetifyPlayer,
            @Qualifier("sportClock") Clock clock) {
        this.gameKeyRepository = gameKeyRepository;
        this.csScoutRepository = csScoutRepository;
        this.leetifyPlayer = leetifyPlayer;
        this.clock = clock;
    }

    public void scoutNext() {
        Optional<String> key = gameKeyRepository.keys().of(GameKey.LEETIFY);
        if (key.isEmpty()) {
            return;
        }
        Instant now = clock.instant();
        List<SteamId> seeds = csScoutRepository.seeds();
        List<CsScoutedPlayer> scouted = csScoutRepository.scouted();
        Optional<SteamId> next = new CsScouting(seeds, scouted, now).next();
        if (next.isEmpty()) {
            return;
        }
        Optional<LeetifyProfile> profile = leetifyPlayer.profile(next.get(), key.get());
        CsScoutedPlayer player = profile.filter(found -> !found.banned())
                .map(found -> playerOf(new ScoutedProfile(found, now), key.get()))
                .orElseGet(() -> new CsScoutedPlayer(next.get(), Optional.empty(), null, List.of(), now));
        csScoutRepository.keep(player);
    }

    private CsScoutedPlayer playerOf(ScoutedProfile scouted, String key) {
        LeetifyProfile profile = scouted.profile();
        List<SteamId> lobbies = profile.faceitLevel().orElse(0) >= LOBBIES_FROM_LEVEL
                ? leetifyPlayer.lobbiesOf(profile.steamId(), key)
                : List.of();
        List<SteamId> teammates = Stream.concat(profile.teammates().stream(), lobbies.stream())
                .distinct()
                .toList();
        return new CsScoutedPlayer(
                profile.steamId(), profile.faceitLevel(), profile.habits(), teammates, scouted.readAt());
    }

    private record ScoutedProfile(LeetifyProfile profile, Instant readAt) {}
}
