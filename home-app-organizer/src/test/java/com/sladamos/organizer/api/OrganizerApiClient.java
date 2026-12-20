package com.sladamos.organizer.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

public class OrganizerApiClient {

    private static final String API = "/api/organizer";

    private final MockMvc mockMvc;

    public OrganizerApiClient(MockMvc mockMvc) {
        this.mockMvc = mockMvc;
    }

    public ResultActions read(String path, Object... variables) throws Exception {
        return mockMvc.perform(get(API + path, variables));
    }

    public ResultActions putJson(String path, String json) throws Exception {
        return mockMvc.perform(
                put(API + path).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    public ResultActions patchJson(String path, String json) throws Exception {
        return mockMvc.perform(
                patch(API + path).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    public ResultActions remove(String path) throws Exception {
        return mockMvc.perform(delete(API + path));
    }

    public ResultActions trash(String taskId) throws Exception {
        return mockMvc.perform(put(API + "/trash/" + taskId));
    }

    public ResultActions restoreFromTrash(String taskId) throws Exception {
        return remove("/trash/" + taskId);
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

    public ResultActions putFile(String path, String name, byte[] content) throws Exception {
        return mockMvc.perform(put(API + path)
                .queryParam("name", name)
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .content(content));
    }

    public String addWarranty(String name, String validUntil) throws Exception {
        String id = UUID.randomUUID().toString();
        putJson("/warranties/" + id, warranty(name, validUntil)).andExpect(status().isCreated());
        return id;
    }

    public String warranty(String name, String validUntil) {
        return "{\"name\":\"" + name + "\",\"validUntil\":\"" + validUntil + "\"}";
    }

    public ResultActions trashWarranty(String warrantyId) throws Exception {
        return mockMvc.perform(put(API + "/warranty-trash/" + warrantyId));
    }

    public String addEquipment(String name) throws Exception {
        String id = UUID.randomUUID().toString();
        putJson("/equipment/" + id, "{\"name\":\"" + name + "\"}").andExpect(status().isCreated());
        return id;
    }

    public ResultActions trashEquipment(String equipmentId) throws Exception {
        return mockMvc.perform(put(API + "/equipment-trash/" + equipmentId));
    }

    public ResultActions pinWarranties(String equipmentId, String... warrantyIds) throws Exception {
        String ids = Stream.of(warrantyIds).map(id -> "\"" + id + "\"").collect(Collectors.joining(","));
        return putJson("/equipment/" + equipmentId + "/warranties", "{\"warrantyIds\":[" + ids + "]}");
    }

    public ResultActions download(String equipmentId) throws Exception {
        return mockMvc.perform(put(API + "/equipment/" + equipmentId + "/manual-download"));
    }

    public String stickyNote(String text, String colour) {
        return "{\"text\":\"" + text + "\",\"colour\":\"" + colour + "\"}";
    }

    public String addStickyNote(String text) throws Exception {
        String id = UUID.randomUUID().toString();
        String note = stickyNote(text, "YELLOW");
        putJson("/sticky-notes/" + id, note).andExpect(status().isCreated());
        return id;
    }

    public ResultActions trashStickyNote(String noteId) throws Exception {
        return mockMvc.perform(put(API + "/sticky-note-trash/" + noteId));
    }

    public ResultActions orderStickyNotes(String... noteIds) throws Exception {
        String ids = String.join("\",\"", noteIds);
        return putJson("/sticky-note-order", "{\"noteIds\":[\"" + ids + "\"]}");
    }

    public String checklist(String name, String kind) {
        return "{\"name\":\"" + name + "\",\"kind\":\"" + kind + "\"}";
    }

    public String addChecklist(String name, String kind) throws Exception {
        String id = UUID.randomUUID().toString();
        putJson("/checklists/" + id, checklist(name, kind)).andExpect(status().isCreated());
        return id;
    }

    public ResultActions changeChecklist(String listId, String items) throws Exception {
        return patchJson("/checklists/" + listId, "{\"items\":" + items + "}");
    }

    public String addChecklistItem(String listId, String text) throws Exception {
        String id = UUID.randomUUID().toString();
        changeChecklist(listId, "{\"" + id + "\":{\"text\":\"" + text + "\"}}").andExpect(status().isOk());
        return id;
    }

    public ResultActions archiveChecklist(String listId) throws Exception {
        return mockMvc.perform(put(API + "/checklist-archive/" + listId));
    }

    public ResultActions trashChecklist(String listId) throws Exception {
        return mockMvc.perform(put(API + "/checklist-trash/" + listId));
    }

    public String addNotePage(String title, String parentId) throws Exception {
        String id = UUID.randomUUID().toString();
        String json = "{\"title\":\"" + title + "\",\"parentId\":" + quoted(parentId) + "}";
        putJson("/note-pages/" + id, json).andExpect(status().isCreated());
        return id;
    }

    public ResultActions writeNotePage(String pageId, String title, String text, long revision) throws Exception {
        String document = "{\\\"type\\\":\\\"doc\\\",\\\"content\\\":[{\\\"type\\\":\\\"text\\\",\\\"text\\\":\\\""
                + text + "\\\"}]}";
        String json = "{\"title\":\"" + title + "\",\"document\":\"" + document + "\",\"revision\":" + revision + "}";
        return putJson("/note-pages/" + pageId + "/content", json);
    }

    public ResultActions moveNotePage(String pageId, String parentId, String beforeId) throws Exception {
        String json = "{\"parentId\":" + quoted(parentId) + ",\"beforeId\":" + quoted(beforeId) + "}";
        return putJson("/note-pages/" + pageId + "/place", json);
    }

    public ResultActions trashNotePage(String pageId) throws Exception {
        return mockMvc.perform(put(API + "/note-page-trash/" + pageId));
    }

    private String quoted(String id) {
        return id == null ? "null" : "\"" + id + "\"";
    }

    public String addTask(String json) throws Exception {
        String id = UUID.randomUUID().toString();
        putJson("/tasks/" + id, json).andExpect(status().isCreated());
        return id;
    }

    public String reminded(String due, String reminder) {
        return "{\"title\":\"Mechanik\",\"due\":" + due + ",\"recurrence\":{\"kind\":\"NONE\"},\"reminder\":" + reminder
                + "}";
    }

    public String oneOff(String title, String date) {
        String due = date == null ? "null" : "{\"date\":\"" + date + "\"}";
        return "{\"title\":\"" + title + "\",\"due\":" + due + ",\"recurrence\":{\"kind\":\"NONE\"}}";
    }

    public String recurring(String title, String date, String kind, String every) {
        return "{\"title\":\"" + title + "\",\"description\":\"\",\"due\":{\"date\":\"" + date
                + "\"},\"recurrence\":{\"kind\":\"" + kind + "\"," + every + "}}";
    }

    public String completion(String doneOn, String next) {
        return "{\"doneOn\":\"" + doneOn + "\",\"next\":\"" + next + "\"}";
    }

    public ResultActions complete(String taskId, String json) throws Exception {
        String completionId = UUID.randomUUID().toString();
        return putJson("/tasks/" + taskId + "/completions/" + completionId, json);
    }
}
