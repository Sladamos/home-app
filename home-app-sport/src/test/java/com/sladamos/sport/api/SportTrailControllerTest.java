package com.sladamos.sport.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sladamos.HomeApp;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(classes = HomeApp.class)
@AutoConfigureMockMvc
class SportTrailControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private SportApiClient api;

    @BeforeEach
    void startEmpty() {
        jdbcTemplate.update("DELETE FROM sport.trip");
        jdbcTemplate.update("DELETE FROM sport.route");
        api = new SportApiClient(mockMvc);
    }

    @Test
    void storesATrackOnceWithItsMeasures() throws Exception {
        String id = UUID.randomUUID().toString();

        api.putJson("/tracks/" + id, api.trackPoints())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.distance").value(2002))
                .andExpect(jsonPath("$.climb").value(150))
                .andExpect(jsonPath("$.descent").value(50))
                .andExpect(jsonPath("$.highest").value(1150))
                .andExpect(jsonPath("$.bounds.south").value(49.232))
                .andExpect(jsonPath("$.bounds.north").value(49.25));
        api.putJson("/tracks/" + id, api.trackPoints().replace("1150", "2000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.highest").value(1150));

        api.read("/tracks/" + id + "/points")
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[1].elevation").value(1150.0));
        api.read("/tracks/" + id + "/gpx")
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/gpx+xml"))
                .andExpect(content().string(containsString("<trkpt lat=\"49.241000\" lon=\"19.981700\">")));
    }

    @Test
    void keepsAtMost2000PointsAndAcceptsATrackWithoutHeightsWhenOffline() throws Exception {
        String points = IntStream.range(0, 4001)
                .mapToObj(index -> "{\"latitude\":" + (49 + index * 0.0001) + ",\"longitude\":19.9}")
                .collect(Collectors.joining(","));
        String id = UUID.randomUUID().toString();

        api.putJson("/tracks/" + id, "{\"points\":[" + points + "]}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.highest").value(nullValue()))
                .andExpect(jsonPath("$.climb").value(0));

        api.read("/tracks/" + id + "/points").andExpect(jsonPath("$", hasSize(2000)));
    }

    @Test
    void refusesTracksThatAreNoLine() throws Exception {
        String path = "/tracks/" + UUID.randomUUID();

        api.putJson(path, "{\"points\":[{\"latitude\":49,\"longitude\":19}]}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("sport.validation.trackPoints"));
        api.putJson(path, "{\"points\":[{\"latitude\":91,\"longitude\":19},{\"latitude\":49,\"longitude\":19}]}")
                .andExpect(jsonPath("$.messageKey").value("sport.validation.trackPoint"));
        api.putJson(path, "{\"points\":[{\"longitude\":19},{\"latitude\":49,\"longitude\":19}]}")
                .andExpect(jsonPath("$.messageKey").value("sport.validation.trackPoint"));
        api.putJson(path, "{}").andExpect(status().isBadRequest());
        api.read(path)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.messageKey").value("sport.track.notFound"));
        api.read(path + "/gpx").andExpect(status().isNotFound());
    }

    @Test
    void readsAGpxFileWithoutStoringIt() throws Exception {
        String gpx = "<gpx><trk><name>Rysy</name><trkseg><trkpt lat=\"49.18\" lon=\"20.08\"><ele>1400</ele></trkpt>"
                + "<trkpt lat=\"49.17\" lon=\"20.09\"><ele>2499</ele></trkpt></trkseg></trk></gpx>";

        mockMvc.perform(post("/api/sport/track-imports")
                        .contentType(MediaType.APPLICATION_OCTET_STREAM)
                        .content(gpx.getBytes(StandardCharsets.UTF_8)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Rysy"))
                .andExpect(jsonPath("$.day").value(nullValue()))
                .andExpect(jsonPath("$.points[1].elevation").value(2499.0));
        mockMvc.perform(post("/api/sport/track-imports")
                        .contentType(MediaType.APPLICATION_OCTET_STREAM)
                        .content("<html/>".getBytes(StandardCharsets.UTF_8)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("sport.validation.gpx"));
    }

    @Test
    void tellsWhenRoutingIsUnreachable() throws Exception {
        api.postJson(
                        "/routing",
                        "{\"kind\":\"HIKE\",\"waypoints\":[{\"latitude\":49.27,\"longitude\":19.98},"
                                + "{\"latitude\":49.25,\"longitude\":19.93}]}")
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.messageKey").value("sport.routing.unavailable"));
        api.postJson(
                        "/routing",
                        "{\"waypoints\":[{\"latitude\":49.27,\"longitude\":19.98},"
                                + "{\"latitude\":49.25,\"longitude\":19.93}]}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("sport.validation.trailKind"));
        api.postJson("/heights", api.trackPoints()).andExpect(status().isServiceUnavailable());
    }

    @Test
    void givesTheMapLayersFromTheSettings() throws Exception {
        api.read("/map-settings")
                .andExpect(jsonPath("$.street.address").value(containsString("{z}")))
                .andExpect(jsonPath("$.topographic.maxZoom").value(17))
                .andExpect(jsonPath("$.hikingTrails.attribution").exists())
                .andExpect(jsonPath("$.cyclingTrails.address").exists());
    }

    @Test
    void addsReadyRoutesInTheOrderTheyCame() throws Exception {
        String track = api.addTrack();
        String id = UUID.randomUUID().toString();

        api.putJson("/routes/" + id, api.route("HIKE", " Giewont ", track))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Giewont"))
                .andExpect(jsonPath("$.region").value("Tatry"))
                .andExpect(jsonPath("$.estimatedSeconds").value(14400))
                .andExpect(jsonPath("$.track.distance").value(2002));
        api.addRoute("RIDE", "Velo Dunajec");

        api.read("/routes").andExpect(jsonPath("$[*].name", contains("Giewont", "Velo Dunajec")));
        api.patchJson("/routes/" + id, "{\"region\":\"Tatry Zachodnie\"}")
                .andExpect(jsonPath("$.region").value("Tatry Zachodnie"))
                .andExpect(jsonPath("$.name").value("Giewont"));
        api.putJson("/routes/" + id, api.route("HIKE", "Giewont", track).replace("14400", "null"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estimatedSeconds").value(nullValue()));
    }

    @Test
    void refusesARouteOrTripOfAnUnknownTrack() throws Exception {
        String unknown = UUID.randomUUID().toString();

        api.putJson("/routes/" + UUID.randomUUID(), api.route("HIKE", "Giewont", unknown))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("sport.track.unknown"));
        api.putJson("/trips/" + UUID.randomUUID(), api.trip("HIKE", "2026-08-14", unknown))
                .andExpect(jsonPath("$.messageKey").value("sport.track.unknown"));
        api.putJson("/routes/" + UUID.randomUUID(), api.route("SWIM", "Giewont", unknown))
                .andExpect(jsonPath("$.messageKey").value("sport.validation.request"));
        api.putJson("/routes/" + UUID.randomUUID(), api.route("HIKE", "", api.addTrack()))
                .andExpect(jsonPath("$.messageKey").value("sport.validation.trailName"));
        api.putJson(
                        "/trips/" + UUID.randomUUID(),
                        api.trip("HIKE", "2026-08-14", api.addTrack()).replace("\"day\":\"2026-08-14\",", ""))
                .andExpect(jsonPath("$.messageKey").value("sport.validation.tripDay"));

        api.read("/routes").andExpect(jsonPath("$", hasSize(0)));
        api.read("/trips").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void recordsTripsNewestFirstAlongAReadyRouteOfTheSameKind() throws Exception {
        String route = api.addRoute("HIKE", "Giewont");
        String bikeRoute = api.addRoute("RIDE", "Velo Dunajec");
        String routeTrack = jsonOf("/routes").split("\"track\":\\{\"id\":\"")[1].substring(0, 36);
        api.addTrip("HIKE", "2026-07-01");
        String along = UUID.randomUUID().toString();
        String trip =
                api.trip("HIKE", "2026-08-14", routeTrack).replace("\"routeId\":null", "\"routeId\":\"" + route + "\"");

        api.putJson("/trips/" + along, trip)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.routeId").value(route))
                .andExpect(jsonPath("$.track.id").value(routeTrack))
                .andExpect(jsonPath("$.durationSeconds").value(18000));
        api.putJson("/trips/" + UUID.randomUUID(), trip.replace(route, bikeRoute))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("sport.route.unknown"));
        api.putJson(
                        "/trips/" + UUID.randomUUID(),
                        trip.replace(route, UUID.randomUUID().toString()))
                .andExpect(jsonPath("$.messageKey").value("sport.route.unknown"));

        api.read("/trips").andExpect(jsonPath("$[*].day", contains("2026-08-14", "2026-07-01")));
        api.patchJson("/trips/" + along, "{\"note\":\"mgła\",\"day\":\"2026-08-15\"}")
                .andExpect(jsonPath("$.note").value("mgła"))
                .andExpect(jsonPath("$.day").value("2026-08-15"))
                .andExpect(jsonPath("$.routeId").value(route));
    }

    @Test
    void keepsDeletedTripsAndRoutesInTheTrashFor30Days() throws Exception {
        String route = api.addRoute("HIKE", "Giewont");
        String trip = api.addTrip("RIDE", "2026-08-14");

        api.putEmpty("/route-trash/" + route).andExpect(status().isNoContent());
        api.putEmpty("/trip-trash/" + trip).andExpect(status().isNoContent());

        api.read("/routes").andExpect(jsonPath("$", hasSize(0)));
        api.read("/trips").andExpect(jsonPath("$", hasSize(0)));
        api.read("/route-trash")
                .andExpect(jsonPath("$[0].name").value("Giewont"))
                .andExpect(jsonPath("$[0].distance").value(2002))
                .andExpect(jsonPath("$[0].purgedOn")
                        .value(LocalDate.now().plusDays(30).toString()));
        api.read("/trip-trash")
                .andExpect(jsonPath("$[0].kind").value("RIDE"))
                .andExpect(jsonPath("$[0].trashedOn").value(LocalDate.now().toString()));
        api.patchJson("/trips/" + trip, "{\"note\":\"x\"}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("sport.entry.inTrash"));

        api.remove("/route-trash/" + route).andExpect(status().isNoContent());
        api.remove("/trip-trash/" + trip).andExpect(status().isNoContent());
        api.read("/routes").andExpect(jsonPath("$", hasSize(1)));
        api.read("/trips").andExpect(jsonPath("$", hasSize(1)));
        api.putEmpty("/trip-trash/" + UUID.randomUUID()).andExpect(status().isNotFound());
    }

    @Test
    void keepsTheTripWhenItsRouteIsRemovedForGood() throws Exception {
        String route = api.addRoute("HIKE", "Giewont");
        String routeTrack = jsonOf("/routes").split("\"track\":\\{\"id\":\"")[1].substring(0, 36);
        String trip = UUID.randomUUID().toString();
        api.putJson(
                        "/trips/" + trip,
                        api.trip("HIKE", "2026-08-14", routeTrack)
                                .replace("\"routeId\":null", "\"routeId\":\"" + route + "\""))
                .andExpect(status().isCreated());

        api.putEmpty("/route-trash/" + route);
        api.remove("/route-trash").andExpect(status().isNoContent());

        api.read("/route-trash").andExpect(jsonPath("$", hasSize(0)));
        api.read("/trips")
                .andExpect(jsonPath("$[0].id").value(trip))
                .andExpect(jsonPath("$[0].routeId").value(nullValue()))
                .andExpect(jsonPath("$[0].track.id").value(routeTrack));
        assertThat(api.read("/tracks/" + routeTrack + "/points")
                        .andReturn()
                        .getResponse()
                        .getStatus())
                .isEqualTo(200);
    }

    private String jsonOf(String path) throws Exception {
        return api.read(path).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }
}
