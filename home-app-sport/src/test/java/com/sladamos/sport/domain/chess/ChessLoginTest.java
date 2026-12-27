package com.sladamos.sport.domain.chess;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class ChessLoginTest {

    @Test
    void keepsALoginOfLettersDigitsDashesAndUnderscores() {
        assertThat(new ChessLogin("  Magnus_Carlsen-1 ").value()).isEqualTo("Magnus_Carlsen-1");
        assertThat(new ChessLogin("Hikaru").address()).isEqualTo("hikaru");
        assertThat(new ChessLogin("abc").value()).isEqualTo("abc");
    }

    @Test
    void refusesWhatChessComDoesNotAllow() {
        assertThatThrownBy(() -> new ChessLogin("ab")).hasMessage("sport.validation.chessLogin");
        assertThatThrownBy(() -> new ChessLogin("a".repeat(26))).hasMessage("sport.validation.chessLogin");
        assertThatThrownBy(() -> new ChessLogin("ala/../ma")).hasMessage("sport.validation.chessLogin");
        assertThatThrownBy(() -> new ChessLogin("ala ma")).hasMessage("sport.validation.chessLogin");
        assertThatThrownBy(() -> new ChessLogin(null)).hasMessage("sport.validation.chessLogin");
    }

    @Test
    void readsTheOpeningFromTheChessComAddress() {
        assertThat(ChessOpening.fromAddress("https://www.chess.com/openings/Sicilian-Defense-Najdorf-Variation-6.Be3"))
                .isEqualTo(new ChessOpening("Sicilian Defense Najdorf"));
        assertThat(ChessOpening.fromAddress("https://www.chess.com/openings/Kings-Pawn-Opening-1...e5-2.Nf3"))
                .isEqualTo(new ChessOpening("Kings Pawn Opening"));
        assertThat(ChessOpening.fromAddress("https://www.chess.com/openings/Caro-Kann-Defense"))
                .isEqualTo(new ChessOpening("Caro Kann Defense"));
        assertThat(ChessOpening.fromAddress("")).isEqualTo(new ChessOpening(""));
        assertThat(ChessOpening.fromAddress(null)).isEqualTo(new ChessOpening(""));
    }

    @Test
    void countsDrawsByTheirChessComNames() {
        assertThat(ChessResult.of("win")).isEqualTo(ChessResult.WIN);
        assertThat(ChessResult.of("agreed")).isEqualTo(ChessResult.DRAW);
        assertThat(ChessResult.of("repetition")).isEqualTo(ChessResult.DRAW);
        assertThat(ChessResult.of("stalemate")).isEqualTo(ChessResult.DRAW);
        assertThat(ChessResult.of("insufficient")).isEqualTo(ChessResult.DRAW);
        assertThat(ChessResult.of("50move")).isEqualTo(ChessResult.DRAW);
        assertThat(ChessResult.of("timevsinsufficient")).isEqualTo(ChessResult.DRAW);
        assertThat(ChessResult.of("checkmated")).isEqualTo(ChessResult.LOSS);
        assertThat(ChessResult.of("resigned")).isEqualTo(ChessResult.LOSS);
    }
}
