package com.sladamos.sport.domain.chess;

import java.util.Optional;

public interface ChessAccountRepository {

    Optional<ChessLogin> login();

    void save(ChessLogin login);

    void forget();
}
