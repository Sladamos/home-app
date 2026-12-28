package com.sladamos.sport.domain.chess;

public record ChessOpening(String name) {

    public ChessOpening {
        name = name == null ? "" : name.strip();
    }
}
