package com.sladamos.sport.application.chess;

import com.sladamos.sport.domain.chess.ChessAccountRepository;
import com.sladamos.sport.domain.chess.ChessGame;
import com.sladamos.sport.domain.chess.ChessLogin;
import com.sladamos.sport.domain.chess.ChessPlayer;
import com.sladamos.sport.domain.chess.ChessRating;
import com.sladamos.sport.domain.chess.ChessRecord;
import com.sladamos.sport.domain.exception.SportRuleViolationException;
import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SportChessService {

    private static final int MONTHS_READ = 6;

    private final ChessAccountRepository chessAccountRepository;
    private final ChessPlayer chessPlayer;
    private final Clock clock;

    public SportChessService(
            ChessAccountRepository chessAccountRepository,
            ChessPlayer chessPlayer,
            @Qualifier("sportClock") Clock clock) {
        this.chessAccountRepository = chessAccountRepository;
        this.chessPlayer = chessPlayer;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public ChessAccountView account() {
        Optional<ChessLogin> login = chessAccountRepository.login();
        return new ChessAccountView(login.map(ChessLogin::value).orElse(null));
    }

    @Transactional
    public ChessAccountView connect(ChessLogin login) {
        chessAccountRepository.save(login);
        return new ChessAccountView(login.value());
    }

    @Transactional
    public void forget() {
        chessAccountRepository.forget();
    }

    public ChessView games() {
        ChessLogin login = chessAccountRepository
                .login()
                .orElseThrow(() -> new SportRuleViolationException("sport.chess.noLogin"));
        YearMonth from = YearMonth.now(clock).minusMonths(MONTHS_READ - 1);
        ChessRecord record = chessPlayer.read(login, from);
        List<ChessRatingView> ratings =
                record.ratings().stream().map(this::ratingViewOf).toList();
        List<ChessGameView> games =
                record.games().stream().map(this::gameViewOf).toList();
        return new ChessView(
                login.value(),
                Instant.now(clock),
                ratings,
                record.tacticsHighest().orElse(null),
                games);
    }

    private ChessRatingView ratingViewOf(ChessRating rating) {
        return new ChessRatingView(
                rating.timeClass(), rating.current(), rating.best().orElse(null));
    }

    private ChessGameView gameViewOf(ChessGame game) {
        return new ChessGameView(
                game.playedAt(),
                game.timeClass(),
                game.colour(),
                game.opponent(),
                game.opponentRating(),
                game.rating(),
                game.result(),
                game.opening().name(),
                game.address());
    }
}
