package com.sladamos.flat.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

public class FlatApiClient {

    private static final String API = "/api/flat";

    private final MockMvc mockMvc;

    public FlatApiClient(MockMvc mockMvc) {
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

    public ResultActions putFile(String path, byte[] content) throws Exception {
        return mockMvc.perform(put(API + path)
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .content(content));
    }

    public ResultActions put(String path) throws Exception {
        return mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put(API + path));
    }

    public ResultActions remove(String path) throws Exception {
        return mockMvc.perform(delete(API + path));
    }

    public String addFlat(String name) throws Exception {
        String id = UUID.randomUUID().toString();
        putJson("/flats/" + id, flat(name)).andExpect(status().isCreated());
        return id;
    }

    public String addPhoto(String flatId) throws Exception {
        String id = UUID.randomUUID().toString();
        putFile("/flats/" + flatId + "/photos/" + id, jpeg()).andExpect(status().isNoContent());
        return id;
    }

    public String flat(String name) {
        return """
                {"name":"%s","link":"https://example.com/oferta","contact":"Pan Marek","notes":"Wolne od czerwca",
                 "costs":{"rent":2600,"administration":420,"utilities":260,"deposit":2600,"commission":100},
                 "facts":{"size":48.5,"rooms":3,"floor":0,"commuteMinutes":22},
                 "amenities":["LIFT","PETS"],
                 "impressions":{"bright":5,"quiet":4,"kitchen":3},
                 "status":"VISIT","visitAt":"2026-12-28T11:00:00"}
                """
                .formatted(name);
    }

    public String layout(long revision) {
        return """
                {"revision":%d,"layout":{
                 "rooms":[{"id":"00000000-0000-0000-0000-000000000001","name":"Salon",
                   "area":{"x":0,"y":0,"width":480,"length":380},"floor":"WOOD"}],
                 "openings":[{"id":"00000000-0000-0000-0000-000000000002","kind":"DOOR",
                   "span":{"direction":"HORIZONTAL","x":100,"y":0,"length":90}}],
                 "items":[{"id":"00000000-0000-0000-0000-000000000003","name":"Sofa","look":"sofa","color":"#5b7fc4",
                   "place":{"x":200,"y":100,"rotation":90},"size":{"width":200,"depth":90,"height":80}}]}}
                """
                .formatted(revision);
    }

    public byte[] jpeg() {
        return new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 1, 2, 3};
    }
}
