package com.sladamos.sport.application.games;

import com.sladamos.sport.domain.exception.SportNotFoundException;
import com.sladamos.sport.domain.games.GameKeyRepository;
import com.sladamos.sport.domain.games.GameKeys;
import com.sladamos.sport.domain.games.cs.CsAccountRepository;
import com.sladamos.sport.domain.games.cs.CsHistoryRepository;
import com.sladamos.sport.domain.games.cs.CsScoutRepository;
import com.sladamos.sport.domain.games.cs.CsScoutedPlayer;
import com.sladamos.sport.domain.games.cs.CsSnapshot;
import com.sladamos.sport.domain.games.cs.LeetifyPlayer;
import com.sladamos.sport.domain.games.cs.LeetifyProfile;
import com.sladamos.sport.domain.games.cs.LeetifyRecord;
import com.sladamos.sport.domain.games.cs.SteamId;
import com.sladamos.sport.domain.games.cs.SteamPerson;
import com.sladamos.sport.domain.games.cs.SteamPlayer;
import com.sladamos.sport.domain.games.cs.SteamProfileAddress;
import com.sladamos.sport.domain.games.cs.SteamRecord;
import com.sladamos.sport.domain.games.lol.LolAccount;
import com.sladamos.sport.domain.games.lol.LolAccountRepository;
import com.sladamos.sport.domain.games.lol.LolCatalogue;
import com.sladamos.sport.domain.games.lol.LolGame;
import com.sladamos.sport.domain.games.lol.LolItem;
import com.sladamos.sport.domain.games.lol.LolLadder;
import com.sladamos.sport.domain.games.lol.LolLiveGame;
import com.sladamos.sport.domain.games.lol.LolMastery;
import com.sladamos.sport.domain.games.lol.LolPendingGame;
import com.sladamos.sport.domain.games.lol.LolPictures;
import com.sladamos.sport.domain.games.lol.LolPlayerRef;
import com.sladamos.sport.domain.games.lol.LolProGame;
import com.sladamos.sport.domain.games.lol.LolProGameRepository;
import com.sladamos.sport.domain.games.lol.LolProPlayerRef;
import com.sladamos.sport.domain.games.lol.LolProProgress;
import com.sladamos.sport.domain.games.lol.LolProProgressRepository;
import com.sladamos.sport.domain.games.lol.LolProServer;
import com.sladamos.sport.domain.games.lol.LolRank;
import com.sladamos.sport.domain.games.lol.LolRankHistoryRepository;
import com.sladamos.sport.domain.games.lol.LolRankSnapshot;
import com.sladamos.sport.domain.games.lol.LolSummoner;
import com.sladamos.sport.domain.games.lol.LolTier;
import com.sladamos.sport.domain.games.lol.RiotPlayer;
import com.sladamos.sport.domain.games.lol.RiotProPlayer;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class FakeGames
        implements GameKeyRepository,
                CsAccountRepository,
                CsHistoryRepository,
                CsScoutRepository,
                SteamPlayer,
                LeetifyPlayer,
                LolAccountRepository,
                LolRankHistoryRepository,
                RiotPlayer,
                LolPictures,
                LolCatalogue,
                LolProGameRepository,
                LolProProgressRepository,
                RiotProPlayer {

    public GameKeys keys = new GameKeys(Map.of());
    public Optional<SteamId> steamId = Optional.empty();
    public final List<CsSnapshot> csSnapshots = new ArrayList<>();
    public SteamRecord steamRecord;
    public final Map<String, SteamId> vanities = new HashMap<>();
    public final List<SteamPerson> people = new ArrayList<>();
    public Optional<LeetifyRecord> leetifyRecord = Optional.empty();
    public List<LolAccount> lolAccounts = new ArrayList<>();
    public final List<LolRankSnapshot> rankSnapshots = new ArrayList<>();
    public final Map<String, LolSummoner> summoners = new HashMap<>();
    public final Map<String, List<LolRank>> ranks = new HashMap<>();
    public final Map<String, List<LolGame>> games = new HashMap<>();
    public final Map<String, List<LolMastery>> masteries = new HashMap<>();
    public final Map<String, LolLiveGame> liveGames = new HashMap<>();
    public final List<String> askedKeys = new ArrayList<>();
    public final List<SteamId> seeds = new ArrayList<>();
    public final Map<Integer, LolItem> catalogueItems = new HashMap<>();
    public final List<LolProGame> proGames = new ArrayList<>();
    public LolProProgress proProgress = new LolProProgress(List.of(), List.of(), 0);
    public final Map<LolProServer, LolLadder> ladders = new HashMap<>();
    public final Map<String, List<String>> soloGames = new HashMap<>();
    public final Map<String, LolProGame> remoteProGames = new HashMap<>();
    public final List<CsScoutedPlayer> scouted = new ArrayList<>();
    public final Map<SteamId, LeetifyProfile> profiles = new HashMap<>();
    public final Map<SteamId, List<SteamId>> lobbies = new HashMap<>();
    public final List<SteamId> askedProfiles = new ArrayList<>();

    @Override
    public GameKeys keys() {
        return keys;
    }

    @Override
    public Optional<SteamId> steamId() {
        return steamId;
    }

    @Override
    public void save(SteamId changed) {
        steamId = Optional.of(changed);
    }

    @Override
    public void forget() {
        steamId = Optional.empty();
    }

    @Override
    public List<CsSnapshot> csSnapshots() {
        return List.copyOf(csSnapshots);
    }

    @Override
    public void add(CsSnapshot snapshot) {
        csSnapshots.add(snapshot);
    }

    @Override
    public SteamId resolve(SteamProfileAddress address, String key) {
        askedKeys.add(key);
        return address.steamId().orElseGet(() -> Optional.ofNullable(
                        vanities.get(address.vanity().orElseThrow()))
                .orElseThrow(() -> new SportNotFoundException("sport.games.noSteamProfile")));
    }

    @Override
    public SteamRecord read(SteamId asked, String key) {
        askedKeys.add(key);
        return steamRecord;
    }

    @Override
    public List<SteamPerson> people(List<SteamId> steamIds, String key) {
        return people.stream()
                .filter(person -> steamIds.contains(person.steamId()))
                .toList();
    }

    @Override
    public Optional<LeetifyProfile> profile(SteamId asked, String key) {
        askedKeys.add(key);
        askedProfiles.add(asked);
        return Optional.ofNullable(profiles.get(asked));
    }

    @Override
    public List<SteamId> lobbiesOf(SteamId asked, String key) {
        return lobbies.getOrDefault(asked, List.of());
    }

    @Override
    public List<SteamId> seeds() {
        return List.copyOf(seeds);
    }

    @Override
    public void seed(List<SteamId> players) {
        players.stream().filter(player -> !seeds.contains(player)).forEach(seeds::add);
    }

    @Override
    public List<CsScoutedPlayer> scouted() {
        return List.copyOf(scouted);
    }

    @Override
    public void keep(CsScoutedPlayer player) {
        scouted.removeIf(known -> known.steamId().equals(player.steamId()));
        scouted.add(player);
    }

    @Override
    public Optional<LeetifyRecord> analysis(SteamId asked, String key) {
        askedKeys.add(key);
        return leetifyRecord;
    }

    @Override
    public List<LolAccount> accounts() {
        return List.copyOf(lolAccounts);
    }

    @Override
    public void add(List<LolRankSnapshot> added) {
        rankSnapshots.addAll(added);
    }

    @Override
    public void save(List<LolAccount> changed) {
        lolAccounts = new ArrayList<>(changed);
    }

    @Override
    public List<LolRankSnapshot> rankSnapshots() {
        return rankSnapshots;
    }

    @Override
    public LolSummoner summoner(LolAccount account, String key) {
        askedKeys.add(key);
        LolSummoner summoner = summoners.get(account.riotId().value());
        if (summoner == null) {
            throw new SportNotFoundException("sport.games.noRiotAccount");
        }
        return summoner;
    }

    @Override
    public List<LolRank> ranks(LolPlayerRef player, String key) {
        return ranks.getOrDefault(player.puuid(), List.of());
    }

    @Override
    public List<LolGame> games(LolPlayerRef player, String key) {
        return games.getOrDefault(player.puuid(), List.of());
    }

    @Override
    public Optional<LolGame> game(String gameId, String key) {
        return games.values().stream()
                .flatMap(List::stream)
                .filter(game -> game.id().equals(gameId))
                .findFirst();
    }

    @Override
    public List<LolMastery> masteries(LolPlayerRef player, String key) {
        return masteries.getOrDefault(player.puuid(), List.of());
    }

    @Override
    public Optional<LolLiveGame> liveGame(LolPlayerRef player, String key) {
        return Optional.ofNullable(liveGames.get(player.puuid()));
    }

    @Override
    public String championOf(int championId) {
        return "champion/" + championId;
    }

    @Override
    public String splashOf(int championId) {
        return "splash/" + championId;
    }

    @Override
    public String championNameOf(int championId) {
        return "Champion " + championId;
    }

    @Override
    public String itemPicture(int item) {
        return "item/" + item;
    }

    @Override
    public String itemNameOf(int item) {
        return "Item " + item;
    }

    @Override
    public String runeNameOf(int rune) {
        return "Rune " + rune;
    }

    @Override
    public String shard(int shard) {
        return "shard/" + shard;
    }

    @Override
    public Optional<LolItem> item(int item) {
        return Optional.ofNullable(catalogueItems.get(item));
    }

    @Override
    public double magicShareOf(int championId) {
        return 0.2;
    }

    @Override
    public List<LolProGame> games() {
        return List.copyOf(proGames);
    }

    @Override
    public boolean knows(String gameId) {
        return proGames.stream().anyMatch(game -> game.id().equals(gameId));
    }

    @Override
    public void add(LolProGame game) {
        proGames.add(game);
    }

    @Override
    public LolProProgress progress() {
        return proProgress;
    }

    @Override
    public void save(LolProProgress progress) {
        proProgress = progress;
    }

    @Override
    public LolLadder ladder(LolProServer server, String key) {
        askedKeys.add(key);
        return ladders.getOrDefault(server, new LolLadder(server, List.of(), Instant.EPOCH));
    }

    @Override
    public List<String> soloGames(LolProPlayerRef player, String key) {
        askedKeys.add(key);
        return soloGames.getOrDefault(player.puuid(), List.of());
    }

    @Override
    public Optional<LolProGame> game(LolPendingGame game, String key) {
        askedKeys.add(key);
        return Optional.ofNullable(remoteProGames.get(game.gameId()));
    }

    @Override
    public String spell(int spell) {
        return "spell/" + spell;
    }

    @Override
    public String rune(int rune) {
        return "rune/" + rune;
    }

    @Override
    public String profileIcon(int icon) {
        return "icon/" + icon;
    }

    @Override
    public String crest(LolTier tier) {
        return "crest/" + tier;
    }
}
