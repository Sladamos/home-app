package com.sladamos.organizer.api;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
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
class OrganizerChecklistControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private OrganizerApiClient api;

    @BeforeEach
    void startEmpty() {
        jdbcTemplate.update("DELETE FROM organizer.checklist");
        api = new OrganizerApiClient(mockMvc);
    }

    private void expectItems(String... texts) throws Exception {
        api.read("/checklists").andExpect(jsonPath("$[0].items[*].text", contains(texts)));
    }

    @Test
    void addsTheNewestListFirst() throws Exception {
        api.addChecklist("Przed wyjazdem", "REUSABLE");
        String id = UUID.randomUUID().toString();

        api.putJson("/checklists/" + id, api.checklist("  Zakupy ", "ONE_TIME"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("Zakupy"))
                .andExpect(jsonPath("$.kind").value("ONE_TIME"))
                .andExpect(jsonPath("$.items", hasSize(0)))
                .andExpect(jsonPath("$.archivedOn").value(nullValue()));

        api.read("/checklists").andExpect(jsonPath("$[*].name", contains("Zakupy", "Przed wyjazdem")));
    }

    @Test
    void changesNameAndKindWithoutTouchingItems() throws Exception {
        String list = api.addChecklist("Basen", "ONE_TIME");
        api.addChecklistItem(list, "Klapki");

        api.putJson("/checklists/" + list, api.checklist("Na basen", "REUSABLE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Na basen"))
                .andExpect(jsonPath("$.kind").value("REUSABLE"))
                .andExpect(jsonPath("$.items[0].text").value("Klapki"));
    }

    @Test
    void refusesAListWithoutNameOrKindAndATooLongName() throws Exception {
        String path = "/checklists/" + UUID.randomUUID();

        api.putJson(path, api.checklist("  ", "ONE_TIME"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("organizer.validation.checklistName"));
        api.putJson(path, api.checklist("n".repeat(101), "ONE_TIME")).andExpect(status().isBadRequest());
        api.putJson(path, "{\"name\":\"Bez rodzaju\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("organizer.validation.checklistKind"));
        api.putJson(path, api.checklist("n".repeat(100), "ONE_TIME")).andExpect(status().isCreated());
    }

    @Test
    void copiesItemsOfAnotherListWithoutTicks() throws Exception {
        String reusable = api.addChecklist("Na basen", "REUSABLE");
        String item = api.addChecklistItem(reusable, "Klapki");
        api.addChecklistItem(reusable, "Ręcznik");
        api.changeChecklist(reusable, "{\"" + item + "\":{\"checked\":true}}");
        String copy = UUID.randomUUID().toString();
        String json = "{\"name\":\"Basen w sobotę\",\"kind\":\"ONE_TIME\",\"copyOf\":\"" + reusable + "\"}";

        api.putJson("/checklists/" + copy, json).andExpect(status().isCreated());
        api.putJson("/checklists/" + copy, json).andExpect(status().isOk());

        api.read("/checklists")
                .andExpect(jsonPath("$[0].items[*].text", contains("Klapki", "Ręcznik")))
                .andExpect(jsonPath("$[0].items[*].checked", contains(false, false)))
                .andExpect(jsonPath("$[1].items[*].checked", contains(true, false)));
        api.putJson(
                        "/checklists/" + UUID.randomUUID(),
                        json.replace(reusable, UUID.randomUUID().toString()))
                .andExpect(status().isNotFound());
    }

    @Test
    void addsTicksRenamesMovesAndRemovesItems() throws Exception {
        String list = api.addChecklist("Zakupy", "ONE_TIME");
        String milk = UUID.randomUUID().toString();
        String bread = UUID.randomUUID().toString();

        api.changeChecklist(list, "{\"" + milk + "\":{\"text\":\" Mleko \"},\"" + bread + "\":{\"text\":\"Chleb\"}}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].text", contains("Mleko", "Chleb")));
        api.changeChecklist(list, "{\"" + milk + "\":{\"checked\":true,\"text\":\"Mleko 2%\"}}")
                .andExpect(jsonPath("$.items[0].text").value("Mleko 2%"))
                .andExpect(jsonPath("$.items[0].checked").value(true));
        api.changeChecklist(list, "{\"" + milk + "\":{\"position\":5}}");
        expectItems("Chleb", "Mleko 2%");

        api.changeChecklist(list, "{\"" + bread + "\":null}").andExpect(status().isOk());
        expectItems("Mleko 2%");

        String back = "{\"" + bread + "\":{\"text\":\"Chleb\",\"checked\":true,\"position\":1}}";
        api.changeChecklist(list, back).andExpect(jsonPath("$.items[0].checked").value(true));
        expectItems("Chleb", "Mleko 2%");
    }

    @Test
    void refusesAnItemWithoutWordsAndATooLongOne() throws Exception {
        String list = api.addChecklist("Zakupy", "ONE_TIME");
        String item = UUID.randomUUID().toString();

        api.changeChecklist(list, "{\"" + item + "\":{\"text\":\"  \"}}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("organizer.validation.checklistItem"));
        api.changeChecklist(list, "{\"" + item + "\":{\"text\":\"" + "n".repeat(201) + "\"}}")
                .andExpect(status().isBadRequest());
        api.patchJson("/checklists/" + list, "{}").andExpect(status().isBadRequest());
        api.changeChecklist(UUID.randomUUID().toString(), "{}").andExpect(status().isNotFound());
        api.changeChecklist(list, "{\"" + item + "\":{\"text\":\"" + "n".repeat(200) + "\"}}")
                .andExpect(status().isOk());
    }

    @Test
    void archivesAListAndBringsItBack() throws Exception {
        String list = api.addChecklist("Zakupy", "ONE_TIME");
        String item = api.addChecklistItem(list, "Mleko");

        api.archiveChecklist(list).andExpect(status().isNoContent());
        api.archiveChecklist(list).andExpect(status().isNoContent());

        api.read("/checklists")
                .andExpect(jsonPath("$[0].archivedOn").value(LocalDate.now().toString()));
        api.changeChecklist(list, "{\"" + item + "\":{\"checked\":true}}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("organizer.checklist.closed"));
        api.putJson("/checklists/" + list, api.checklist("Inna", "ONE_TIME"))
                .andExpect(status().isUnprocessableContent());

        api.remove("/checklist-archive/" + list).andExpect(status().isNoContent());
        api.read("/checklists").andExpect(jsonPath("$[0].archivedOn").value(nullValue()));
    }

    @Test
    void comesBackFromTheTrashToTheArchiveItWasIn() throws Exception {
        String archived = api.addChecklist("Mikołajki", "ONE_TIME");
        String open = api.addChecklist("Zakupy", "ONE_TIME");
        api.addChecklistItem(archived, "Świeca");
        api.archiveChecklist(archived);

        api.trashChecklist(archived).andExpect(status().isNoContent());

        api.read("/checklists").andExpect(jsonPath("$[*].id", contains(open)));
        String purgedOn = LocalDate.now().plusDays(30).toString();
        api.read("/checklist-trash")
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Mikołajki"))
                .andExpect(jsonPath("$[0].items").value(1))
                .andExpect(jsonPath("$[0].purgedOn").value(purgedOn));
        api.putJson("/checklists/" + archived, api.checklist("Zmiana w koszu", "ONE_TIME"))
                .andExpect(status().isUnprocessableContent());

        api.remove("/checklist-trash/" + archived).andExpect(status().isNoContent());
        api.read("/checklists")
                .andExpect(jsonPath("$[1].archivedOn").value(LocalDate.now().toString()))
                .andExpect(jsonPath("$[1].items[0].text").value("Świeca"));
    }

    @Test
    void emptiesOnlyTheTrash() throws Exception {
        String dropped = api.addChecklist("Stara", "ONE_TIME");
        api.addChecklistItem(dropped, "Mleko");
        api.addChecklist("Zostaje", "REUSABLE");
        api.trashChecklist(dropped);

        api.remove("/checklist-trash").andExpect(status().isNoContent());

        api.read("/checklist-trash").andExpect(jsonPath("$", hasSize(0)));
        api.read("/checklists").andExpect(jsonPath("$[*].name", contains("Zostaje")));
        api.trashChecklist(dropped)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.messageKey").value("organizer.checklist.notFound"));
    }
}
