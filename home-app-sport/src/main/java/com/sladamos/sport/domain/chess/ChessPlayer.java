package com.sladamos.sport.domain.chess;

import java.time.YearMonth;

public interface ChessPlayer {

    ChessRecord read(ChessLogin login, YearMonth from);
}
