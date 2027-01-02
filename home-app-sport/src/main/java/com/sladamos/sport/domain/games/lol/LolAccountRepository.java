package com.sladamos.sport.domain.games.lol;

import java.util.List;

public interface LolAccountRepository {

    List<LolAccount> accounts();

    void save(List<LolAccount> accounts);
}
