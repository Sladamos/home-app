package com.sladamos.sport.api;

import com.sladamos.sport.api.request.PutCsAccountRequest;
import com.sladamos.sport.api.request.PutGameKeyRequest;
import com.sladamos.sport.api.request.PutLolAccountsRequest;
import com.sladamos.sport.application.games.CsView;
import com.sladamos.sport.application.games.GamesSettingsView;
import com.sladamos.sport.application.games.LolLiveGameView;
import com.sladamos.sport.application.games.LolMatchView;
import com.sladamos.sport.application.games.LolView;
import com.sladamos.sport.application.games.SportCsService;
import com.sladamos.sport.application.games.SportGamesSettingsService;
import com.sladamos.sport.application.games.SportLolService;
import com.sladamos.sport.domain.games.GameKey;
import com.sladamos.sport.domain.games.cs.SteamProfileAddress;
import com.sladamos.sport.domain.games.lol.LolAccount;
import com.sladamos.sport.domain.games.lol.LolServer;
import com.sladamos.sport.domain.games.lol.RiotId;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/sport", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Sport games")
public class SportGamesController {

    private final SportGamesSettingsService sportGamesSettingsService;
    private final SportCsService sportCsService;
    private final SportLolService sportLolService;
    private final SportGamesRequestMapper sportGamesRequestMapper;

    public SportGamesController(
            SportGamesSettingsService sportGamesSettingsService,
            SportCsService sportCsService,
            SportLolService sportLolService,
            SportGamesRequestMapper sportGamesRequestMapper) {
        this.sportGamesSettingsService = sportGamesSettingsService;
        this.sportCsService = sportCsService;
        this.sportLolService = sportLolService;
        this.sportGamesRequestMapper = sportGamesRequestMapper;
    }

    @GetMapping("/games-settings")
    @ApiResponse(responseCode = "200", description = "Which keys this computer keeps and the game accounts")
    public GamesSettingsView sportGamesSettings() {
        return sportGamesSettingsService.settings();
    }

    @PutMapping("/game-keys/{key}")
    @ApiResponse(responseCode = "200", description = "The key is kept on this computer only")
    public GamesSettingsView putSportGameKey(@PathVariable GameKey key, @RequestBody PutGameKeyRequest request) {
        return sportGamesSettingsService.keep(key, request.value());
    }

    @DeleteMapping("/game-keys/{key}")
    @ApiResponse(responseCode = "200", description = "The key is forgotten")
    public GamesSettingsView forgetSportGameKey(@PathVariable GameKey key) {
        return sportGamesSettingsService.forget(key);
    }

    @PutMapping("/cs-account")
    @ApiResponse(responseCode = "200", description = "The Steam profile is kept")
    public GamesSettingsView putSportCsAccount(@RequestBody PutCsAccountRequest request) {
        SteamProfileAddress address = new SteamProfileAddress(request.profile());
        return sportGamesSettingsService.connect(address);
    }

    @DeleteMapping("/cs-account")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The Steam profile is forgotten")
    public void forgetSportCsAccount() {
        sportGamesSettingsService.forgetSteam();
    }

    @PutMapping("/lol-accounts")
    @ApiResponse(responseCode = "200", description = "The League of Legends accounts are kept in this order")
    public GamesSettingsView putSportLolAccounts(@RequestBody PutLolAccountsRequest request) {
        List<LolAccount> accounts = sportGamesRequestMapper.accountsOf(request);
        return sportGamesSettingsService.keepLolAccounts(accounts);
    }

    @GetMapping("/cs")
    @ApiResponse(responseCode = "200", description = "Steam profile, lifetime statistics and Leetify matches")
    public CsView sportCs() {
        return sportCsService.read();
    }

    @GetMapping("/lol")
    @ApiResponse(responseCode = "200", description = "Ranks, recent games and masteries of every account")
    public LolView sportLol() {
        return sportLolService.read();
    }

    @GetMapping("/lol-games/{gameId}")
    @ApiResponse(responseCode = "200", description = "Both teams of one League of Legends game")
    public LolMatchView sportLolGame(@PathVariable String gameId, @RequestParam LolServer server) {
        return sportLolService.game(gameId, server);
    }

    @GetMapping("/lol-live")
    @ApiResponse(responseCode = "200", description = "The game an account is playing now")
    public LolLiveGameView sportLolLive(@RequestParam String riotId) {
        RiotId account = new RiotId(riotId);
        return sportLolService.live(account);
    }
}
