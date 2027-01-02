package com.sladamos.sport.infrastructure.persistence;

import com.sladamos.sport.domain.games.cs.CsAccountRepository;
import com.sladamos.sport.domain.games.cs.SteamId;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class JpaCsAccountRepository implements CsAccountRepository {

    private static final String STEAM_ID = "games.cs.steam-id";

    private final SettingJpaEntityRepository settingJpaEntityRepository;

    public JpaCsAccountRepository(SettingJpaEntityRepository settingJpaEntityRepository) {
        this.settingJpaEntityRepository = settingJpaEntityRepository;
    }

    @Override
    public Optional<SteamId> steamId() {
        return settingJpaEntityRepository
                .findById(STEAM_ID)
                .map(SettingJpaEntity::getValue)
                .map(SteamId::new);
    }

    @Override
    public void save(SteamId steamId) {
        SettingJpaEntity setting =
                settingJpaEntityRepository.findById(STEAM_ID).orElseGet(() -> new SettingJpaEntity(STEAM_ID));
        setting.setValue(steamId.value());
        settingJpaEntityRepository.saveAndFlush(setting);
    }

    @Override
    public void forget() {
        settingJpaEntityRepository.deleteById(STEAM_ID);
        settingJpaEntityRepository.flush();
    }
}
