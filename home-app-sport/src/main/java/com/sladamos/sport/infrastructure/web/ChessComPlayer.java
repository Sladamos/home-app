package com.sladamos.sport.infrastructure.web;

import com.sladamos.sport.domain.chess.ChessColour;
import com.sladamos.sport.domain.chess.ChessGame;
import com.sladamos.sport.domain.chess.ChessLogin;
import com.sladamos.sport.domain.chess.ChessPlayer;
import com.sladamos.sport.domain.chess.ChessRating;
import com.sladamos.sport.domain.chess.ChessRecord;
import com.sladamos.sport.domain.chess.ChessTimeClass;
import com.sladamos.sport.domain.exception.SportNotFoundException;
import java.net.URI;
import java.time.Instant;
import java.time.YearMonth;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

@Component
public class ChessComPlayer implements ChessPlayer {

    private static final String UNAVAILABLE = "sport.chess.unavailable";
    private static final String NO_PLAYER = "sport.chess.noPlayer";
    private static final String STANDARD_RULES = "chess";
    private static final Pattern ECO_URL = Pattern.compile("\\[ECOUrl \"([^\"]*)\"]");
    private static final Pattern ARCHIVE_MONTH = Pattern.compile("/games/(\\d{4})/(\\d{2})$");
    private static final Map<ChessTimeClass, String> RATING_FIELDS = Map.of(
            ChessTimeClass.RAPID, "chess_rapid",
            ChessTimeClass.BLITZ, "chess_blitz",
            ChessTimeClass.BULLET, "chess_bullet",
            ChessTimeClass.DAILY, "chess_daily");

    private final SportWebProperties sportWebProperties;
    private final SportWebClient sportWebClient;
    private final ChessComNames chessComNames;

    public ChessComPlayer(
            SportWebProperties sportWebProperties, SportWebClient sportWebClient, ChessComNames chessComNames) {
        this.sportWebProperties = sportWebProperties;
        this.sportWebClient = sportWebClient;
        this.chessComNames = chessComNames;
    }

    @Override
    public ChessRecord read(ChessLogin login, YearMonth from) {
        JsonNode stats = sportWebClient
                .jsonUnlessMissing(addressOf(login, "/stats"), UNAVAILABLE)
                .orElseThrow(() -> new SportNotFoundException(NO_PLAYER));
        List<ChessRating> ratings = Stream.of(ChessTimeClass.values())
                .flatMap(timeClass -> ratingOf(stats, timeClass).stream())
                .toList();
        JsonNode tactics = stats.path("tactics").path("highest").path("rating");
        Optional<Integer> tacticsHighest = tactics.isNumber() ? Optional.of(tactics.asInt()) : Optional.empty();
        JsonNode archives = sportWebClient.json(addressOf(login, "/games/archives"), UNAVAILABLE);
        List<ChessGame> games = archives.path("archives")
                .valueStream()
                .flatMap(archive -> monthOf(archive.asString()).stream())
                .filter(month -> !month.isBefore(from))
                .flatMap(month -> gamesOf(login, month))
                .toList();
        return new ChessRecord(ratings, tacticsHighest, games);
    }

    private Optional<ChessRating> ratingOf(JsonNode stats, ChessTimeClass timeClass) {
        JsonNode field = stats.path(RATING_FIELDS.get(timeClass));
        JsonNode current = field.path("last").path("rating");
        if (!current.isNumber()) {
            return Optional.empty();
        }
        JsonNode best = field.path("best").path("rating");
        Optional<Integer> bestRating = best.isNumber() ? Optional.of(best.asInt()) : Optional.empty();
        return Optional.of(new ChessRating(timeClass, current.asInt(), bestRating));
    }

    private Optional<YearMonth> monthOf(String archive) {
        Matcher matcher = ARCHIVE_MONTH.matcher(archive == null ? "" : archive);
        if (!matcher.find()) {
            return Optional.empty();
        }
        return Optional.of(YearMonth.of(Integer.parseInt(matcher.group(1)), Integer.parseInt(matcher.group(2))));
    }

    private Stream<ChessGame> gamesOf(ChessLogin login, YearMonth month) {
        String path = String.format(Locale.ROOT, "/games/%04d/%02d", month.getYear(), month.getMonthValue());
        JsonNode answer = sportWebClient.json(addressOf(login, path), UNAVAILABLE);
        return answer.path("games")
                .valueStream()
                .filter(game -> STANDARD_RULES.equals(game.path("rules").asString()))
                .flatMap(game -> gameOf(login, game).stream());
    }

    private Optional<ChessGame> gameOf(ChessLogin login, JsonNode game) {
        JsonNode white = game.path("white");
        JsonNode black = game.path("black");
        boolean playedWhite =
                login.value().equalsIgnoreCase(white.path("username").asString());
        boolean playedBlack =
                login.value().equalsIgnoreCase(black.path("username").asString());
        Optional<ChessTimeClass> timeClass = timeClassOf(game.path("time_class").asString());
        if ((!playedWhite && !playedBlack) || timeClass.isEmpty()) {
            return Optional.empty();
        }
        JsonNode own = playedWhite ? white : black;
        JsonNode other = playedWhite ? black : white;
        return Optional.of(new ChessGame(
                Instant.ofEpochSecond(game.path("end_time").asLong()),
                timeClass.get(),
                playedWhite ? ChessColour.WHITE : ChessColour.BLACK,
                other.path("username").asString(),
                other.path("rating").asInt(),
                own.path("rating").asInt(),
                chessComNames.resultOf(own.path("result").asString()),
                chessComNames.openingOf(openingAddressOf(game)),
                game.path("url").asString()));
    }

    private String openingAddressOf(JsonNode game) {
        String eco = game.path("eco").asString();
        if (eco != null && !eco.isEmpty()) {
            return eco;
        }
        Matcher matcher = ECO_URL.matcher(game.path("pgn").asString(""));
        return matcher.find() ? matcher.group(1) : "";
    }

    private Optional<ChessTimeClass> timeClassOf(String name) {
        return Stream.of(ChessTimeClass.values())
                .filter(timeClass -> timeClass.name().equalsIgnoreCase(name))
                .findFirst();
    }

    private URI addressOf(ChessLogin login, String path) {
        return URI.create(sportWebProperties.chessAddress() + "/player/" + login.address() + path);
    }
}
