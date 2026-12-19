package com.sladamos.organizer.api;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sladamos.HomeApp;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(classes = HomeApp.class)
@AutoConfigureMockMvc
class OrganizerStickyNoteControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private OrganizerApiClient api;

    @BeforeEach
    void startEmpty() {
        jdbcTemplate.update("DELETE FROM organizer.sticky_note");
        api = new OrganizerApiClient(mockMvc);
    }

    private void expectTexts(String... texts) throws Exception {
        api.read("/sticky-notes").andExpect(status().isOk()).andExpect(jsonPath("$[*].text", contains(texts)));
    }

    @Test
    void putsANewNoteFirstWithItsDay() throws Exception {
        api.addStickyNote("Pierwsza");
        String id = UUID.randomUUID().toString();

        api.putJson("/sticky-notes/" + id, api.stickyNote(" Filmy:\\r\\n– Diuna 2 ", "GREEN"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.text").value("Filmy:\n– Diuna 2"))
                .andExpect(jsonPath("$.colour").value("GREEN"))
                .andExpect(jsonPath("$.addedOn").value(LocalDate.now().toString()));

        expectTexts("Filmy:\n– Diuna 2", "Pierwsza");
    }

    @Test
    void changesANoteWithoutMovingIt() throws Exception {
        String older = api.addStickyNote("Starsza");
        api.addStickyNote("Nowsza");

        api.putJson("/sticky-notes/" + older, api.stickyNote("Poprawiona", "PINK"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.colour").value("PINK"));

        expectTexts("Nowsza", "Poprawiona");
    }

    @Test
    void refusesANoteWithoutWordsOrColourAndATooLongOne() throws Exception {
        String path = "/sticky-notes/" + UUID.randomUUID();

        api.putJson(path, api.stickyNote(" \\n ", "BLUE"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("organizer.validation.noteText"));
        api.putJson(path, api.stickyNote("n".repeat(1001), "BLUE")).andExpect(status().isBadRequest());
        api.putJson(path, "{\"text\":\"Bez koloru\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("organizer.validation.noteColour"));
        api.putJson(path, api.stickyNote("Zły kolor", "GOLD")).andExpect(status().isBadRequest());

        api.read("/sticky-notes").andExpect(jsonPath("$", hasSize(0)));
        api.putJson(path, api.stickyNote("n".repeat(1000), "BLUE")).andExpect(status().isCreated());
    }

    @Test
    void keepsTheChosenOrder() throws Exception {
        String first = api.addStickyNote("A");
        String second = api.addStickyNote("B");
        String third = api.addStickyNote("C");

        api.orderStickyNotes(first, third, second).andExpect(status().isNoContent());
        expectTexts("A", "C", "B");
        api.orderStickyNotes(first, third, second).andExpect(status().isNoContent());
        expectTexts("A", "C", "B");

        api.addStickyNote("D");
        expectTexts("D", "A", "C", "B");
    }

    @Test
    void ordersWithoutTheNotesItDoesNotKnow() throws Exception {
        String first = api.addStickyNote("A");
        String second = api.addStickyNote("B");
        api.addStickyNote("Z telefonu");

        api.orderStickyNotes(UUID.randomUUID().toString(), first, second).andExpect(status().isNoContent());

        expectTexts("Z telefonu", "A", "B");
    }

    @Test
    void refusesAnOrderThatNamesNothingOrANoteTwice() throws Exception {
        String note = api.addStickyNote("A");

        api.orderStickyNotes(note, note)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("organizer.validation.noteOrder"));
        api.putJson("/sticky-note-order", "{}").andExpect(status().isBadRequest());
        api.putJson("/sticky-note-order", "{\"noteIds\":[null]}").andExpect(status().isBadRequest());
    }

    @Test
    void comesBackFromTheTrashToItsPlace() throws Exception {
        api.addStickyNote("A");
        String settled = api.addStickyNote("B");
        api.addStickyNote("C");

        api.trashStickyNote(settled).andExpect(status().isNoContent());
        api.trashStickyNote(settled).andExpect(status().isNoContent());

        expectTexts("C", "A");
        String purgedOn = LocalDate.now().plusDays(30).toString();
        api.read("/sticky-note-trash")
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].text").value("B"))
                .andExpect(jsonPath("$[0].colour").value("YELLOW"))
                .andExpect(jsonPath("$[0].purgedOn").value(purgedOn));
        api.putJson("/sticky-notes/" + settled, api.stickyNote("Zmiana w koszu", "BLUE"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("organizer.note.inTrash"));

        api.remove("/sticky-note-trash/" + settled).andExpect(status().isNoContent());
        expectTexts("C", "B", "A");
    }

    @Test
    void emptiesOnlyTheTrash() throws Exception {
        String settled = api.addStickyNote("A");
        api.addStickyNote("B");
        api.trashStickyNote(settled);

        api.remove("/sticky-note-trash").andExpect(status().isNoContent());

        api.read("/sticky-note-trash").andExpect(jsonPath("$", hasSize(0)));
        expectTexts("B");
        api.remove("/sticky-note-trash/" + settled)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.messageKey").value("organizer.note.notFound"));
        api.trashStickyNote(UUID.randomUUID().toString()).andExpect(status().isNotFound());
    }
}
