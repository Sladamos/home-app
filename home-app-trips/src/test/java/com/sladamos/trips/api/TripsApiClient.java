package com.sladamos.trips.api;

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

public class TripsApiClient {

    private static final String API = "/api/trips";

    private final MockMvc mockMvc;

    public TripsApiClient(MockMvc mockMvc) {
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

    public String addTrip(String place, String startsOn, String endsOn) throws Exception {
        String id = UUID.randomUUID().toString();
        String dates = startsOn == null ? "" : ",\"startsOn\":\"" + startsOn + "\",\"endsOn\":\"" + endsOn + "\"";
        putJson("/trips/" + id, "{\"place\":\"" + place + "\"" + dates + "}").andExpect(status().isCreated());
        return id;
    }

    public String addIdea(String place) throws Exception {
        return addTrip(place, null, null);
    }

    public String addPlace(String tripId, String json) throws Exception {
        String id = UUID.randomUUID().toString();
        putJson("/places/" + id, "{\"tripId\":\"" + tripId + "\"," + json + "}").andExpect(status().isCreated());
        return id;
    }

    public String addCost(String tripId, String json) throws Exception {
        String id = UUID.randomUUID().toString();
        putJson("/costs/" + id, "{\"tripId\":\"" + tripId + "\"," + json + "}").andExpect(status().isCreated());
        return id;
    }
}
