package com.sladamos.organizer.api;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sladamos.HomeApp;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(classes = HomeApp.class)
@AutoConfigureMockMvc
class OrganizerNoteDrawingControllerTest {

    private static final String DRAWING =
            """
            {"strokes":[
              {"shape":"PEN","colour":"INK","width":3,"points":[{"x":1.5,"y":2},{"x":30,"y":40.25}]},
              {"shape":"CIRCLE","colour":"RED","width":12,"points":[{"x":100,"y":100},{"x":150,"y":100}]}]}""";

    @Autowired
    private MockMvc mockMvc;

    private OrganizerApiClient api;

    private String path;

    @BeforeEach
    void chooseId() {
        api = new OrganizerApiClient(mockMvc);
        path = "/note-drawings/" + UUID.randomUUID();
    }

    @Test
    void keepsADrawingUnderTheIdSentByTheClient() throws Exception {
        api.putJson(path, DRAWING).andExpect(status().isCreated());

        api.read(path)
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", containsString("immutable")))
                .andExpect(jsonPath("$.strokes", hasSize(2)))
                .andExpect(jsonPath("$.strokes[0].shape").value("PEN"))
                .andExpect(jsonPath("$.strokes[0].colour").value("INK"))
                .andExpect(jsonPath("$.strokes[0].width").value(3))
                .andExpect(jsonPath("$.strokes[0].points[1].x").value(30.0))
                .andExpect(jsonPath("$.strokes[0].points[1].y").value(40.25))
                .andExpect(jsonPath("$.strokes[1].shape").value("CIRCLE"));
    }

    @Test
    void neverChangesAStoredDrawing() throws Exception {
        api.putJson(path, DRAWING);

        api.putJson(path, DRAWING.replace("RED", "BLUE")).andExpect(status().isOk());

        api.read(path).andExpect(jsonPath("$.strokes[1].colour").value("RED"));
    }

    @Test
    void doesNotKnowADrawingThatWasNotStored() throws Exception {
        api.read(path)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.messageKey").value("organizer.page.drawingNotFound"));
    }

    @Test
    void refusesADrawingThatCannotBeShown() throws Exception {
        for (String wrong : new String[] {
            "{}",
            "{\"strokes\":[]}",
            "{\"strokes\":[null]}",
            DRAWING.replace("\"width\":3", "\"width\":0"),
            DRAWING.replace("\"width\":3,", ""),
            DRAWING.replace("PEN", "SPRAY"),
            DRAWING.replace("\"x\":1.5,", ""),
            DRAWING.replace("{\"x\":150,\"y\":100}", "null")
        }) {
            api.putJson(path, wrong).andExpect(status().isBadRequest());
        }
        api.read(path).andExpect(status().isNotFound());
    }
}
