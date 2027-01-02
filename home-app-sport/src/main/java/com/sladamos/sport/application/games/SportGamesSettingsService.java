package com.sladamos.sport.application.games;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import com.sladamos.sport.domain.exception.SportRuleViolationException;
import com.sladamos.sport.domain.games.GameKey;
import com.sladamos.sport.domain.games.GameKeyRepository;
import com.sladamos.sport.domain.games.GameKeys;
import com.sladamos.sport.domain.games.cs.CsAccountRepository;
import com.sladamos.sport.domain.games.cs.SteamId;
import com.sladamos.sport.domain.games.cs.SteamPlayer;
import com.sladamos.sport.domain.games.cs.SteamProfileAddress;
import com.sladamos.sport.domain.games.lol.LolAccount;
import com.sladamos.sport.domain.games.lol.LolAccountRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SportGamesSettingsService {

    private static final int MOST_LOL_ACCOUNTS = 10;

    private final GameKeyRepository gameKeyRepository;
    private final CsAccountRepository csAccountRepository;
    private final LolAccountRepository lolAccountRepository;
    private final SteamPlayer steamPlayer;

    public SportGamesSettingsService(
            GameKeyRepository gameKeyRepository,
            CsAccountRepository csAccountRepository,
            LolAccountRepository lolAccountRepository,
            SteamPlayer steamPlayer) {
        this.gameKeyRepository = gameKeyRepository;
        this.csAccountRepository = csAccountRepository;
        this.lolAccountRepository = lolAccountRepository;
        this.steamPlayer = steamPlayer;
    }

    @Transactional(readOnly = true)
    public GamesSettingsView settings() {
        GameKeys keys = gameKeyRepository.keys();
        List<GameKey> known = List.of(GameKey.values()).stream()
                .filter(key -> keys.known().contains(key))
                .toList();
        Optional<SteamId> steamId = csAccountRepository.steamId();
        List<LolAccountView> accounts = lolAccountRepository.accounts().stream()
                .map(account -> new LolAccountView(account.riotId().value(), account.server()))
                .toList();
        return new GamesSettingsView(known, steamId.map(SteamId::value).orElse(null), accounts);
    }

    @Transactional
    public GamesSettingsView keep(GameKey key, String value) {
        GameKeys keys = gameKeyRepository.keys();
        gameKeyRepository.save(keys.with(key, value));
        return settings();
    }

    @Transactional
    public GamesSettingsView forget(GameKey key) {
        GameKeys keys = gameKeyRepository.keys();
        gameKeyRepository.save(keys.without(key));
        return settings();
    }

    @Transactional
    public GamesSettingsView connect(SteamProfileAddress address) {
        SteamId steamId = address.steamId().orElseGet(() -> resolved(address));
        csAccountRepository.save(steamId);
        return settings();
    }

    @Transactional
    public void forgetSteam() {
        csAccountRepository.forget();
    }

    @Transactional
    public GamesSettingsView keepLolAccounts(List<LolAccount> accounts) {
        List<LolAccount> distinct = new ArrayList<>();
        accounts.stream()
                .filter(account ->
                        distinct.stream().noneMatch(kept -> kept.riotId().sameAs(account.riotId())))
                .forEach(distinct::add);
        if (distinct.size() > MOST_LOL_ACCOUNTS) {
            throw new InvalidSportValueException("sport.validation.lolAccounts");
        }
        lolAccountRepository.save(distinct);
        return settings();
    }

    private SteamId resolved(SteamProfileAddress address) {
        GameKeys keys = gameKeyRepository.keys();
        String key =
                keys.of(GameKey.STEAM).orElseThrow(() -> new SportRuleViolationException("sport.games.noSteamKey"));
        return steamPlayer.resolve(address, key);
    }
}
