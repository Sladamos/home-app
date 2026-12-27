package com.sladamos.sport.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.sport.domain.exception.SportServiceUnavailableException;
import com.sladamos.sport.domain.trail.TrackLine;
import com.sladamos.sport.domain.trail.TrackPoint;
import com.sladamos.sport.domain.trail.TrailKind;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class SportWebAdaptersTest {

    private final List<String> questions = new ArrayList<>();
    private HttpServer server;
    private String routingAnswer;
    private int answerStatus;
    private SportWebProperties sportWebProperties;
    private SportWebClient sportWebClient;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/brouter", exchange -> answer(exchange, routingAnswer));
        server.createContext("/elevation", exchange -> answer(exchange, heightsFor(exchange)));
        server.start();
        String base = "http://127.0.0.1:" + server.getAddress().getPort();
        answerStatus = 200;
        sportWebProperties = new SportWebProperties(
                Duration.ofSeconds(2),
                URI.create(base + "/brouter"),
                "hiking-beta",
                "trekking",
                URI.create(base + "/elevation"),
                URI.create(base + "/pub"));
        sportWebClient =
                new SportWebClient(sportWebProperties, JsonMapper.builder().build());
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void routesAlongTrailsWithTheProfileOfTheKind() {
        routingAnswer = "{\"features\":[{\"geometry\":{\"coordinates\":"
                + "[[19.98,49.27,1010],[19.95,49.26,1400],[19.93,49.25,1894]]}}]}";
        BRouterTrailRouting routing = new BRouterTrailRouting(sportWebProperties, sportWebClient);

        TrackLine hike = routing.along(TrailKind.HIKE, waypoints(2));
        routing.along(TrailKind.RIDE, waypoints(2));

        assertThat(hike.points())
                .containsExactly(
                        new TrackPoint(49.27, 19.98, Optional.of(1010.0)),
                        new TrackPoint(49.26, 19.95, Optional.of(1400.0)),
                        new TrackPoint(49.25, 19.93, Optional.of(1894.0)));
        assertThat(questions.get(0)).contains("profile=hiking-beta").contains("lonlats=19.900000,49.000000%7C");
        assertThat(questions.get(1)).contains("profile=trekking");
    }

    @Test
    void tellsWhenTheRoutingCannotHelp() {
        BRouterTrailRouting routing = new BRouterTrailRouting(sportWebProperties, sportWebClient);
        routingAnswer = "{\"features\":[]}";

        assertThatThrownBy(() -> routing.along(TrailKind.HIKE, waypoints(2)))
                .isInstanceOf(SportServiceUnavailableException.class)
                .hasMessage("sport.routing.unavailable");
        answerStatus = 500;
        assertThatThrownBy(() -> routing.along(TrailKind.HIKE, waypoints(2))).hasMessage("sport.routing.unavailable");
    }

    @Test
    void fillsOnlyTheMissingHeightsAskingFor100PointsAtOnce() {
        List<TrackPoint> points = new ArrayList<>(waypoints(250).points());
        points.set(0, points.getFirst().atHeight(Optional.of(5.0)));
        OpenMeteoTrackHeights heights = new OpenMeteoTrackHeights(sportWebProperties, sportWebClient);

        TrackLine filled = heights.filled(new TrackLine(points));

        assertThat(questions).hasSize(3);
        assertThat(filled.points().getFirst().elevation()).contains(5.0);
        assertThat(filled.points().get(1).elevation()).contains(1001.0);
        assertThat(filled.points().getLast().elevation()).contains(1049.0);
        assertThat(filled.lacksHeights()).isFalse();
    }

    @Test
    void tellsWhenTheHeightsCannotBeRead() {
        OpenMeteoTrackHeights heights = new OpenMeteoTrackHeights(sportWebProperties, sportWebClient);
        answerStatus = 503;

        assertThatThrownBy(() -> heights.filled(waypoints(2)))
                .isInstanceOf(SportServiceUnavailableException.class)
                .hasMessage("sport.heights.unavailable");
    }

    private TrackLine waypoints(int count) {
        List<TrackPoint> points = IntStream.range(0, count)
                .mapToObj(index -> new TrackPoint(49 + index * 0.001, 19.9, Optional.empty()))
                .toList();
        return new TrackLine(points);
    }

    private String heightsFor(HttpExchange exchange) {
        String query = exchange.getRequestURI().getQuery();
        String latitudes = query.substring("latitude=".length(), query.indexOf('&'));
        int count = latitudes.split(",").length;
        String heights = IntStream.range(0, count)
                .mapToObj(index -> String.valueOf(1000 + index))
                .collect(Collectors.joining(","));
        return "{\"elevation\":[" + heights + "]}";
    }

    private void answer(HttpExchange exchange, String body) throws IOException {
        questions.add(exchange.getRequestURI().toString());
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(answerStatus, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }
}
