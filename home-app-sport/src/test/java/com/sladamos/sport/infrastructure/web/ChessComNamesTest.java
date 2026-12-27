package com.sladamos.sport.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.sport.domain.chess.ChessOpening;
import com.sladamos.sport.domain.chess.ChessResult;
import org.junit.jupiter.api.Test;

class ChessComNamesTest {

    private final ChessComNames chessComNames = new ChessComNames();

    @Test
    void readsTheOpeningFromTheChessComAddressWithoutTheMoves() {
        assertThat(chessComNames.openingOf("https://www.chess.com/openings/Sicilian-Defense-Najdorf-Variation-6.Be3"))
                .isEqualTo(new ChessOpening("Sicilian Defense Najdorf"));
        assertThat(chessComNames.openingOf("https://www.chess.com/openings/Kings-Pawn-Opening-1...e5-2.Nf3"))
                .isEqualTo(new ChessOpening("Kings Pawn Opening"));
        assertThat(chessComNames.openingOf("https://www.chess.com/openings/Caro-Kann-Defense"))
                .isEqualTo(new ChessOpening("Caro Kann Defense"));
        assertThat(chessComNames.openingOf("https://www.chess.com/openings/Scandinavian-Defense-2...Qxd5"))
                .isEqualTo(new ChessOpening("Scandinavian Defense"));
        assertThat(chessComNames.openingOf("")).isEqualTo(new ChessOpening(""));
        assertThat(chessComNames.openingOf(null)).isEqualTo(new ChessOpening(""));
    }

    @Test
    void countsDrawsByTheirChessComNames() {
        assertThat(chessComNames.resultOf("win")).isEqualTo(ChessResult.WIN);
        assertThat(chessComNames.resultOf("agreed")).isEqualTo(ChessResult.DRAW);
        assertThat(chessComNames.resultOf("repetition")).isEqualTo(ChessResult.DRAW);
        assertThat(chessComNames.resultOf("stalemate")).isEqualTo(ChessResult.DRAW);
        assertThat(chessComNames.resultOf("insufficient")).isEqualTo(ChessResult.DRAW);
        assertThat(chessComNames.resultOf("50move")).isEqualTo(ChessResult.DRAW);
        assertThat(chessComNames.resultOf("timevsinsufficient")).isEqualTo(ChessResult.DRAW);
        assertThat(chessComNames.resultOf("checkmated")).isEqualTo(ChessResult.LOSS);
        assertThat(chessComNames.resultOf("resigned")).isEqualTo(ChessResult.LOSS);
        assertThat(chessComNames.resultOf(null)).isEqualTo(ChessResult.LOSS);
    }
}
