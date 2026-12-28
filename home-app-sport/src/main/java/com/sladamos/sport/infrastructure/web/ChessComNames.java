package com.sladamos.sport.infrastructure.web;

import com.sladamos.sport.domain.chess.ChessOpening;
import com.sladamos.sport.domain.chess.ChessResult;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class ChessComNames {

    private static final String OPENINGS = "/openings/";
    private static final int WORDS = 3;
    private static final String WIN = "win";
    private static final Set<String> DRAWS =
            Set.of("agreed", "repetition", "stalemate", "insufficient", "50move", "timevsinsufficient");

    public ChessOpening openingOf(String address) {
        if (address == null || !address.contains(OPENINGS)) {
            return new ChessOpening("");
        }
        String tail = address.substring(address.indexOf(OPENINGS) + OPENINGS.length());
        String name = Arrays.stream(tail.split("-"))
                .takeWhile(word -> !word.isEmpty() && word.chars().noneMatch(Character::isDigit))
                .limit(WORDS)
                .collect(Collectors.joining(" "));
        return new ChessOpening(name);
    }

    public ChessResult resultOf(String chessComResult) {
        if (WIN.equals(chessComResult)) {
            return ChessResult.WIN;
        }
        boolean draw = chessComResult != null && DRAWS.contains(chessComResult);
        return draw ? ChessResult.DRAW : ChessResult.LOSS;
    }
}
