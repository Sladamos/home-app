package com.sladamos.book.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.UUID;
import javax.imageio.ImageIO;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

public class BookApiClient {

    private final MockMvc mockMvc;

    public BookApiClient(MockMvc mockMvc) {
        this.mockMvc = mockMvc;
    }

    public UUID addBook(String json) throws Exception {
        String body = mockMvc.perform(post("/api/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String id = JsonPath.read(body, "$.id");
        return UUID.fromString(id);
    }

    public UUID addBook(String title, String copyJson) throws Exception {
        return addBook("{\"title\":\"" + title + "\",\"authors\":[\"Frank Herbert\"],\"copy\":" + copyJson + "}");
    }

    public ResultActions book(UUID id) throws Exception {
        return mockMvc.perform(get("/api/books/" + id));
    }

    public ResultActions action(String path, String json) throws Exception {
        return mockMvc.perform(
                post(path).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    public ResultActions action(String path) throws Exception {
        return mockMvc.perform(post(path));
    }

    public UUID uploadCover(UUID bookId) throws Exception {
        byte[] image = pngImage();
        mockMvc.perform(put("/api/books/" + bookId + "/cover")
                        .contentType(MediaType.IMAGE_PNG)
                        .content(image))
                .andExpect(status().isNoContent());
        String body = book(bookId).andReturn().getResponse().getContentAsString();
        String coverId = JsonPath.read(body, "$.coverId");
        return UUID.fromString(coverId);
    }

    private byte[] pngImage() {
        BufferedImage image = new BufferedImage(120, 180, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        try {
            ImageIO.write(image, "png", png);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
        return png.toByteArray();
    }
}
