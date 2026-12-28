package com.sladamos.sport.infrastructure.persistence;

import com.sladamos.sport.domain.chess.ChessAccountRepository;
import com.sladamos.sport.domain.chess.ChessLogin;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class JpaChessAccountRepository implements ChessAccountRepository {

    private static final String CHESS_LOGIN = "chess.login";

    private final SettingJpaEntityRepository settingJpaEntityRepository;

    public JpaChessAccountRepository(SettingJpaEntityRepository settingJpaEntityRepository) {
        this.settingJpaEntityRepository = settingJpaEntityRepository;
    }

    @Override
    public Optional<ChessLogin> login() {
        return settingJpaEntityRepository
                .findById(CHESS_LOGIN)
                .map(SettingJpaEntity::getValue)
                .map(ChessLogin::new);
    }

    @Override
    public void save(ChessLogin login) {
        SettingJpaEntity setting =
                settingJpaEntityRepository.findById(CHESS_LOGIN).orElseGet(() -> new SettingJpaEntity(CHESS_LOGIN));
        setting.setValue(login.value());
        settingJpaEntityRepository.saveAndFlush(setting);
    }

    @Override
    public void forget() {
        settingJpaEntityRepository.deleteById(CHESS_LOGIN);
        settingJpaEntityRepository.flush();
    }
}
