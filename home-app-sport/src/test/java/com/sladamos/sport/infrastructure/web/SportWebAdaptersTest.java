package com.sladamos.sport.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import com.sladamos.sport.domain.exception.SportServiceUnavailableException;
import com.sladamos.sport.domain.trail.TrackLine;
import com.sladamos.sport.domain.trail.TrackPoint;
import com.sladamos.sport.domain.trail.TrailKind;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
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
    private boolean unknownHeights;
    private SportWebProperties sportWebProperties;
    private SportWebClient sportWebClient;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/valhalla/route", exchange -> answer(exchange, routingAnswer));
        server.createContext("/valhalla/height", exchange -> answer(exchange, heightsFor(exchange)));
        server.start();
        String base = "http://127.0.0.1:" + server.getAddress().getPort();
        answerStatus = 200;
        sportWebProperties = new SportWebProperties(
                Duration.ofSeconds(2),
                URI.create(base + "/valhalla/route"),
                "pedestrian",
                "bicycle",
                URI.create(base + "/valhalla/height"),
                URI.create(base + "/pub"));
        sportWebClient =
                new SportWebClient(sportWebProperties, JsonMapper.builder().build());
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void routesAlongPathsWithTheCostingOfTheKindJoiningTheLegs() {
        routingAnswer =
                "{\"trip\":{\"legs\":[{\"shape\":\"_ne~|A_mnbe@~oR~qy@\"}," + "{\"shape\":\"_}q}|A_zs`e@~oR~`f@\"}]}}";
        ValhallaTrailRouting routing =
                new ValhallaTrailRouting(sportWebProperties, sportWebClient, new ValhallaShapes());

        TrackLine hike = routing.along(TrailKind.HIKE, waypoints(3));
        routing.along(TrailKind.RIDE, waypoints(2));

        assertThat(hike.points())
                .containsExactly(
                        new TrackPoint(49.27, 19.98, Optional.empty()),
                        new TrackPoint(49.26, 19.95, Optional.empty()),
                        new TrackPoint(49.25, 19.93, Optional.empty()));
        String hikeQuestion = URLDecoder.decode(questions.get(0), StandardCharsets.UTF_8);
        assertThat(hikeQuestion)
                .contains("\"costing\":\"pedestrian\"")
                .contains("\"max_hiking_difficulty\":6")
                .contains("{\"lat\":49.000000,\"lon\":19.900000}");
        assertThat(URLDecoder.decode(questions.get(1), StandardCharsets.UTF_8)).contains("\"costing\":\"bicycle\"");
    }

    @Test
    void readsTheHeightsAlongTheLegFromTheSameAnswer() {
        routingAnswer = "{\"trip\":{\"legs\":[{\"shape\":\"_ne~|A_mnbe@~oR~qy@\","
                + "\"elevation_interval\":5000,\"elevation\":[1000,2000]}]}}";
        ValhallaTrailRouting routing =
                new ValhallaTrailRouting(sportWebProperties, sportWebClient, new ValhallaShapes());

        TrackLine hike = routing.along(TrailKind.HIKE, waypoints(2));

        TrackPoint start = new TrackPoint(49.27, 19.98, Optional.empty());
        double walked = start.metresTo(new TrackPoint(49.26, 19.95, Optional.empty()));
        assertThat(hike.points().getFirst().elevation()).contains(1000.0);
        assertThat(hike.points().getLast().elevation().orElseThrow()).isCloseTo(1000 + walked / 5, within(0.01));
        assertThat(URLDecoder.decode(questions.get(0), StandardCharsets.UTF_8)).contains("\"elevation_interval\":");
    }

    @Test
    void keepsTheLastKnownHeightPastTheEndOfTheHeights() {
        routingAnswer = "{\"trip\":{\"legs\":[{\"shape\":\"_ne~|A_mnbe@~oR~qy@\","
                + "\"elevation_interval\":100,\"elevation\":[1000,1050]}]}}";
        ValhallaTrailRouting routing =
                new ValhallaTrailRouting(sportWebProperties, sportWebClient, new ValhallaShapes());

        TrackLine hike = routing.along(TrailKind.HIKE, waypoints(2));

        assertThat(hike.points().getLast().elevation()).contains(1050.0);
    }

    @Test
    void tellsWhenTheRoutingCannotHelp() {
        ValhallaTrailRouting routing =
                new ValhallaTrailRouting(sportWebProperties, sportWebClient, new ValhallaShapes());
        routingAnswer = "{\"trip\":{\"legs\":[]}}";

        assertThatThrownBy(() -> routing.along(TrailKind.HIKE, waypoints(2)))
                .isInstanceOf(SportServiceUnavailableException.class)
                .hasMessage("sport.routing.unavailable");
        routingAnswer = "{\"error_code\":171,\"error\":\"No suitable edges near location\"}";
        answerStatus = 400;
        assertThatThrownBy(() -> routing.along(TrailKind.HIKE, waypoints(2))).hasMessage("sport.routing.unavailable");
    }

    @Test
    void refusesTooManyWaypoints() {
        ValhallaTrailRouting routing =
                new ValhallaTrailRouting(sportWebProperties, sportWebClient, new ValhallaShapes());

        assertThatThrownBy(() -> routing.along(TrailKind.HIKE, waypoints(51)))
                .isInstanceOf(InvalidSportValueException.class)
                .hasMessage("sport.validation.waypoints");
        assertThat(questions).isEmpty();
    }

    @Test
    void fillsOnlyTheMissingHeightsAskingFor200PointsAtOnce() {
        List<TrackPoint> points = new ArrayList<>(waypoints(450).points());
        points.set(0, points.getFirst().atHeight(Optional.of(5.0)));
        ValhallaTrackHeights heights = new ValhallaTrackHeights(sportWebProperties, sportWebClient);

        TrackLine filled = heights.filled(new TrackLine(points));

        assertThat(questions).hasSize(3);
        assertThat(URLDecoder.decode(questions.get(0), StandardCharsets.UTF_8))
                .contains("\"shape\":[{\"lat\":49.000000,\"lon\":19.900000},");
        assertThat(filled.points().getFirst().elevation()).contains(5.0);
        assertThat(filled.points().get(1).elevation()).contains(1001.0);
        assertThat(filled.points().getLast().elevation()).contains(1049.0);
        assertThat(filled.lacksHeights()).isFalse();
    }

    @Test
    void leavesAPointWithoutAHeightWhenNoneIsKnownThere() {
        ValhallaTrackHeights heights = new ValhallaTrackHeights(sportWebProperties, sportWebClient);
        unknownHeights = true;

        TrackLine filled = heights.filled(waypoints(2));

        assertThat(filled.points().getFirst().elevation()).contains(1000.0);
        assertThat(filled.points().getLast().elevation()).isEmpty();
    }

    @Test
    void tellsWhenTheHeightsCannotBeRead() {
        ValhallaTrackHeights heights = new ValhallaTrackHeights(sportWebProperties, sportWebClient);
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
        String question = URLDecoder.decode(exchange.getRequestURI().getRawQuery(), StandardCharsets.UTF_8);
        int count = question.split("\"lat\"").length - 1;
        String heights = IntStream.range(0, count)
                .mapToObj(index -> unknownHeights && index == count - 1 ? "null" : String.valueOf(1000 + index % 200))
                .collect(Collectors.joining(","));
        return "{\"height\":[" + heights + "]}";
    }

    private void answer(HttpExchange exchange, String body) throws IOException {
        questions.add(exchange.getRequestURI().toString());
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(answerStatus, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }
}
