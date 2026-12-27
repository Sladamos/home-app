package com.sladamos.sport.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

public class SportApiClient {

    private static final String API = "/api/sport";

    private final MockMvc mockMvc;

    public SportApiClient(MockMvc mockMvc) {
        this.mockMvc = mockMvc;
    }

    public ResultActions read(String path) throws Exception {
        return mockMvc.perform(get(API + path));
    }

    public ResultActions putJson(String path, String json) throws Exception {
        return mockMvc.perform(
                put(API + path).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    public ResultActions patchJson(String path, String json) throws Exception {
        return mockMvc.perform(
                patch(API + path).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    public ResultActions postJson(String path, String json) throws Exception {
        return mockMvc.perform(
                post(API + path).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    public ResultActions putEmpty(String path) throws Exception {
        return mockMvc.perform(put(API + path));
    }

    public ResultActions remove(String path) throws Exception {
        return mockMvc.perform(delete(API + path));
    }

    public ResultActions restore(byte[] backup) throws Exception {
        return mockMvc.perform(put(API + "/backup")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .content(backup));
    }

    public ResultActions inspect(byte[] backup) throws Exception {
        return mockMvc.perform(post(API + "/backup/summary")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .content(backup));
    }

    public byte[] download() throws Exception {
        return mockMvc.perform(get(API + "/backup"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsByteArray();
    }

    public String swim(String day, int distance) {
        return "{\"day\":\"" + day + "\",\"place\":{\"name\":\"Basen OSiR\",\"poolLength\":25},"
                + "\"effort\":{\"distance\":" + distance + ",\"durationSeconds\":1950},"
                + "\"style\":\"FRONT_CRAWL\",\"note\":\"\"}";
    }

    public String addSwim(String day, int distance) throws Exception {
        String id = UUID.randomUUID().toString();
        putJson("/swims/" + id, swim(day, distance)).andExpect(status().isCreated());
        return id;
    }

    public String weight(String day, int grams) {
        return "{\"day\":\"" + day + "\",\"grams\":" + grams + "}";
    }

    public String addWeight(String day, int grams) throws Exception {
        String id = UUID.randomUUID().toString();
        putJson("/weights/" + id, weight(day, grams)).andExpect(status().isCreated());
        return id;
    }

    public String bloodPressure(String measuredAt, int systolic, int diastolic) {
        return "{\"measuredAt\":\"" + measuredAt + "\",\"reading\":{\"systolic\":" + systolic + ",\"diastolic\":"
                + diastolic + ",\"pulse\":64}}";
    }

    public String addBloodPressure(String measuredAt, int systolic, int diastolic) throws Exception {
        String id = UUID.randomUUID().toString();
        putJson("/blood-pressures/" + id, bloodPressure(measuredAt, systolic, diastolic))
                .andExpect(status().isCreated());
        return id;
    }

    public String exercise(String name, String kind) {
        return "{\"name\":\"" + name + "\",\"kind\":\"" + kind + "\"}";
    }

    public String addExercise(String name, String kind) throws Exception {
        String id = UUID.randomUUID().toString();
        putJson("/exercises/" + id, exercise(name, kind)).andExpect(status().isCreated());
        return id;
    }

    public String planExercise(String exerciseId, int sets, int countFrom, int countTo) {
        return "{\"exerciseId\":\"" + exerciseId + "\",\"sets\":" + sets + ",\"countFrom\":" + countFrom
                + ",\"countTo\":" + countTo + ",\"countStep\":1,\"weightStepGrams\":2500}";
    }

    public String planDay(String name, String weekday, String exercises) {
        return "{\"name\":\"" + name + "\",\"weekday\":\"" + weekday + "\",\"exercises\":[" + exercises + "]}";
    }

    public String plan(String name, String days) {
        return "{\"name\":\"" + name + "\",\"days\":[" + days + "]}";
    }

    public String addPlan(String name, String days) throws Exception {
        String id = UUID.randomUUID().toString();
        putJson("/plans/" + id, plan(name, days)).andExpect(status().isCreated());
        return id;
    }

    public String workoutSet(int count, int weightGrams) {
        return "{\"count\":" + count + ",\"weightGrams\":" + weightGrams + "}";
    }

    public String workoutExercise(String exerciseId, String sets) {
        return "{\"exerciseId\":\"" + exerciseId + "\",\"sets\":[" + sets + "]}";
    }

    public String workout(String day, String name, String exercises) {
        return "{\"day\":\"" + day + "\",\"name\":\"" + name + "\",\"durationSeconds\":3600,\"note\":\"\","
                + "\"exercises\":[" + exercises + "]}";
    }

    public String addWorkout(String day, String name, String exercises) throws Exception {
        String id = UUID.randomUUID().toString();
        putJson("/workouts/" + id, workout(day, name, exercises)).andExpect(status().isCreated());
        return id;
    }

    public String trackPoints() {
        return "{\"points\":[{\"latitude\":49.2320,\"longitude\":19.9817,\"elevation\":1000},"
                + "{\"latitude\":49.2410,\"longitude\":19.9817,\"elevation\":1150},"
                + "{\"latitude\":49.2500,\"longitude\":19.9817,\"elevation\":1100}]}";
    }

    public String addTrack() throws Exception {
        String id = UUID.randomUUID().toString();
        putJson("/tracks/" + id, trackPoints()).andExpect(status().isCreated());
        return id;
    }

    public String route(String kind, String name, String trackId) {
        return "{\"kind\":\"" + kind + "\",\"name\":\"" + name + "\",\"region\":\"Tatry\","
                + "\"estimatedSeconds\":14400,\"note\":\"\",\"trackId\":\"" + trackId + "\"}";
    }

    public String addRoute(String kind, String name) throws Exception {
        String id = UUID.randomUUID().toString();
        putJson("/routes/" + id, route(kind, name, addTrack())).andExpect(status().isCreated());
        return id;
    }

    public String trip(String kind, String day, String trackId) {
        return "{\"kind\":\"" + kind + "\",\"name\":\"Giewont\",\"day\":\"" + day + "\","
                + "\"durationSeconds\":18000,\"note\":\"\",\"trackId\":\"" + trackId + "\",\"routeId\":null}";
    }

    public String addTrip(String kind, String day) throws Exception {
        String id = UUID.randomUUID().toString();
        putJson("/trips/" + id, trip(kind, day, addTrack())).andExpect(status().isCreated());
        return id;
    }

    public String cruise(String name, String from) {
        String to = java.time.LocalDate.parse(from).plusDays(6).toString();
        return "{\"name\":\"" + name + "\",\"from\":\"" + from + "\",\"to\":\"" + to + "\","
                + "\"board\":{\"yacht\":\"Zawisza Czarny\",\"role\":\"WATCH_OFFICER\",\"skipper\":\"Marek\","
                + "\"crew\":\"Ania, Kuba\"},\"sailing\":{\"hours\":62,\"nightHours\":14},\"waypoints\":["
                + "{\"latitude\":54.52,\"longitude\":18.55,\"name\":\"Gdynia\"},"
                + "{\"latitude\":54.60,\"longitude\":18.80,\"name\":\"Hel\"}]}";
    }

    public String addCruise(String name, String from) throws Exception {
        String id = UUID.randomUUID().toString();
        putJson("/cruises/" + id, cruise(name, from)).andExpect(status().isCreated());
        return id;
    }

    public String logbookEntry(String at, String text) {
        return "{\"at\":\"" + at + "\",\"windForce\":4,\"windDirection\":\"W\",\"course\":95,"
                + "\"text\":\"" + text + "\"}";
    }
}
