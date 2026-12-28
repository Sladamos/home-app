package com.sladamos.sport.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.sport.domain.chess.ChessColour;
import com.sladamos.sport.domain.chess.ChessGame;
import com.sladamos.sport.domain.chess.ChessLogin;
import com.sladamos.sport.domain.chess.ChessRecord;
import com.sladamos.sport.domain.chess.ChessResult;
import com.sladamos.sport.domain.chess.ChessTimeClass;
import com.sladamos.sport.domain.exception.SportNotFoundException;
import com.sladamos.sport.domain.exception.SportServiceUnavailableException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class ChessComPlayerTest {

    private static final String STATS = "{\"chess_rapid\":{\"last\":{\"rating\":1180},\"best\":{\"rating\":1250}},"
            + "\"chess_blitz\":{\"last\":{\"rating\":950}},\"tactics\":{\"highest\":{\"rating\":1740}}}";

    private final List<String> questions = new ArrayList<>();
    private final Map<String, String> answers = new java.util.HashMap<>();
    private int status;
    private HttpServer server;
    private ChessComPlayer chessComPlayer;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/pub", this::answer);
        server.start();
        String base = "http://127.0.0.1:" + server.getAddress().getPort();
        status = 200;
        SportWebProperties properties = new SportWebProperties(
                Duration.ofSeconds(2),
                URI.create(base + "/brouter"),
                "hiking-beta",
                "trekking",
                URI.create(base + "/elevation"),
                URI.create(base + "/pub"));
        SportWebClient client =
                new SportWebClient(properties, JsonMapper.builder().build());
        chessComPlayer = new ChessComPlayer(properties, client, new ChessComNames());
        answers.put("/pub/player/ola/stats", STATS);
        answers.put(
                "/pub/player/ola/games/archives",
                "{\"archives\":[\"https://elsewhere.example/pub/player/ola/games/2026/05\","
                        + "\"https://api.chess.com/pub/player/ola/games/2026/11\","
                        + "\"https://api.chess.com/pub/player/ola/games/2026/12\"]}");
        answers.put("/pub/player/ola/games/2026/11", "{\"games\":[" + game(1764500000L, "chess", "win", "lose") + "]}");
        answers.put(
                "/pub/player/ola/games/2026/12",
                "{\"games\":[" + game(1766000000L, "chess960", "win", "lose") + ","
                        + game(1766100000L, "chess", "checkmated", "win") + ","
                        + game(1766200000L, "chess", "agreed", "agreed") + "]}");
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void readsRatingsTacticsAndTheGamesOfTheAskedMonths() {
        ChessRecord record = chessComPlayer.read(new ChessLogin("Ola"), YearMonth.of(2026, 7));

        assertThat(record.ratings())
                .extracting(rating -> rating.timeClass() + ":" + rating.current() + ":"
                        + rating.best().orElse(0))
                .containsExactly("RAPID:1180:1250", "BLITZ:950:0");
        assertThat(record.tacticsHighest()).contains(1740);
        assertThat(record.games()).hasSize(3);
        ChessGame first = record.games().get(0);
        assertThat(first.playedAt()).isEqualTo(Instant.ofEpochSecond(1764500000L));
        assertThat(first.colour()).isEqualTo(ChessColour.WHITE);
        assertThat(first.opponent()).isEqualTo("rival");
        assertThat(first.opponentRating()).isEqualTo(1210);
        assertThat(first.rating()).isEqualTo(1190);
        assertThat(first.result()).isEqualTo(ChessResult.WIN);
        assertThat(first.timeClass()).isEqualTo(ChessTimeClass.RAPID);
        assertThat(first.opening().name()).isEqualTo("Italian Game Two");
        assertThat(first.address()).isEqualTo("https://www.chess.com/game/live/1764500000");
        assertThat(record.games())
                .extracting(ChessGame::result)
                .containsExactly(ChessResult.WIN, ChessResult.LOSS, ChessResult.DRAW);
        assertThat(questions).doesNotContain("/pub/player/ola/games/2026/05");
    }

    @Test
    void readsOnlyArchivesFromTheAskedMonthOn() {
        ChessRecord record = chessComPlayer.read(new ChessLogin("ola"), YearMonth.of(2026, 12));

        assertThat(record.games()).hasSize(2);
        assertThat(questions).doesNotContain("/pub/player/ola/games/2026/11");
    }

    @Test
    void tellsAnUnknownPlayerFromAnUnreachableChessCom() {
        assertThatThrownBy(() -> chessComPlayer.read(new ChessLogin("nobody"), YearMonth.of(2026, 7)))
                .isInstanceOf(SportNotFoundException.class)
                .hasMessage("sport.chess.noPlayer");
        status = 500;
        assertThatThrownBy(() -> chessComPlayer.read(new ChessLogin("ola"), YearMonth.of(2026, 7)))
                .isInstanceOf(SportServiceUnavailableException.class)
                .hasMessage("sport.chess.unavailable");
    }

    private String game(long endTime, String rules, String whiteResult, String blackResult) {
        return "{\"url\":\"https://www.chess.com/game/live/" + endTime + "\",\"end_time\":" + endTime
                + ",\"rules\":\"" + rules + "\",\"time_class\":\"rapid\","
                + "\"eco\":\"https://www.chess.com/openings/Italian-Game-Two-Knights-Defense-4.d3\","
                + "\"white\":{\"username\":\"Ola\",\"rating\":1190,\"result\":\"" + whiteResult + "\"},"
                + "\"black\":{\"username\":\"rival\",\"rating\":1210,\"result\":\"" + blackResult + "\"}}";
    }

    private void answer(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        questions.add(path);
        String body = answers.get(path);
        int code = status != 200 ? status : body == null ? 404 : 200;
        byte[] bytes = (body == null ? "{}" : body).getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(code, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }
}
