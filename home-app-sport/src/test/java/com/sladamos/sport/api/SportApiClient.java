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
}
