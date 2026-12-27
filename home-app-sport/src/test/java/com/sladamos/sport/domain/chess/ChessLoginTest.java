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
}
