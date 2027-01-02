package com.sladamos.sport.infrastructure.persistence;

import com.sladamos.sport.domain.games.lol.LolAccount;
import com.sladamos.sport.domain.games.lol.LolAccountRepository;
import com.sladamos.sport.domain.games.lol.LolServer;
import com.sladamos.sport.domain.games.lol.RiotId;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.springframework.stereotype.Repository;

@Repository
public class JpaLolAccountRepository implements LolAccountRepository {

    private static final String PREFIX = "games.lol.account.";
    private static final String SEPARATOR = "|";

    private final SettingJpaEntityRepository settingJpaEntityRepository;

    public JpaLolAccountRepository(SettingJpaEntityRepository settingJpaEntityRepository) {
        this.settingJpaEntityRepository = settingJpaEntityRepository;
    }

    @Override
    public List<LolAccount> accounts() {
        return settingJpaEntityRepository.findByNameStartingWith(PREFIX).stream()
                .sorted(Comparator.comparingInt(setting -> positionOf(setting.getName())))
                .flatMap(setting -> accountOf(setting.getValue()).stream())
                .toList();
    }

    @Override
    public void save(List<LolAccount> accounts) {
        List<SettingJpaEntity> known = settingJpaEntityRepository.findByNameStartingWith(PREFIX);
        settingJpaEntityRepository.deleteAll(known);
        settingJpaEntityRepository.flush();
        List<SettingJpaEntity> settings = IntStream.range(0, accounts.size())
                .mapToObj(position -> settingOf(position, accounts.get(position)))
                .toList();
        settingJpaEntityRepository.saveAllAndFlush(settings);
    }

    private SettingJpaEntity settingOf(int position, LolAccount account) {
        SettingJpaEntity setting = new SettingJpaEntity(PREFIX + position);
        setting.setValue(account.server().name() + SEPARATOR + account.riotId().value());
        return setting;
    }

    private int positionOf(String name) {
        String position = name.substring(PREFIX.length());
        boolean number = !position.isEmpty() && position.chars().allMatch(Character::isDigit);
        return number ? Integer.parseInt(position) : Integer.MAX_VALUE;
    }

    private Optional<LolAccount> accountOf(String value) {
        int separator = value.indexOf(SEPARATOR);
        if (separator < 0) {
            return Optional.empty();
        }
        String server = value.substring(0, separator);
        return Stream.of(LolServer.values())
                .filter(one -> one.name().equals(server))
                .findFirst()
                .map(found -> new LolAccount(new RiotId(value.substring(separator + 1)), found));
    }
}
