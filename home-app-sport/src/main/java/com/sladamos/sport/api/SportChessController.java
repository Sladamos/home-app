package com.sladamos.sport.api;

import com.sladamos.sport.api.request.PutChessAccountRequest;
import com.sladamos.sport.application.chess.ChessAccountView;
import com.sladamos.sport.application.chess.ChessView;
import com.sladamos.sport.application.chess.SportChessService;
import com.sladamos.sport.domain.chess.ChessLogin;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/sport", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Sport chess")
public class SportChessController {

    private final SportChessService sportChessService;

    public SportChessController(SportChessService sportChessService) {
        this.sportChessService = sportChessService;
    }

    @GetMapping("/chess-account")
    public ChessAccountView sportChessAccount() {
        return sportChessService.account();
    }

    @PutMapping("/chess-account")
    @ApiResponse(responseCode = "200", description = "The chess.com login is kept")
    public ChessAccountView putSportChessAccount(@RequestBody PutChessAccountRequest request) {
        ChessLogin login = new ChessLogin(request.login());
        return sportChessService.connect(login);
    }

    @DeleteMapping("/chess-account")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ApiResponse(responseCode = "204", description = "The chess.com login is forgotten")
    public void forgetSportChessAccount() {
        sportChessService.forget();
    }

    @GetMapping("/chess")
    @ApiResponse(responseCode = "200", description = "Ratings and the games of the last 6 months from chess.com")
    public ChessView sportChess() {
        return sportChessService.games();
    }
}
