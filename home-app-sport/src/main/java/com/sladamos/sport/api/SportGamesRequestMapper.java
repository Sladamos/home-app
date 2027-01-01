package com.sladamos.sport.api;

import com.sladamos.sport.api.request.LolAccountRequest;
import com.sladamos.sport.api.request.PutLolAccountsRequest;
import com.sladamos.sport.domain.exception.InvalidSportValueException;
import com.sladamos.sport.domain.games.lol.LolAccount;
import com.sladamos.sport.domain.games.lol.RiotId;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class SportGamesRequestMapper {

    public List<LolAccount> accountsOf(PutLolAccountsRequest request) {
        return request.accounts().stream().map(this::accountOf).toList();
    }

    private LolAccount accountOf(LolAccountRequest request) {
        if (request == null || request.server() == null) {
            throw new InvalidSportValueException("sport.validation.lolServer");
        }
        return new LolAccount(new RiotId(request.riotId()), request.server());
    }
}
