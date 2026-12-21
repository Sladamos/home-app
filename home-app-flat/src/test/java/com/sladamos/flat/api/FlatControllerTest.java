package com.sladamos.flat.api;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sladamos.HomeApp;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(classes = HomeApp.class)
@AutoConfigureMockMvc
class FlatControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private FlatApiClient api;

    @BeforeEach
    void startEmpty() {
        new FlatTables(jdbcTemplate).clear();
        api = new FlatApiClient(mockMvc);
    }

    @Test
    void keepsEverythingWrittenAboutAFlat() throws Exception {
        String id = UUID.randomUUID().toString();

        api.putJson("/flats/" + id, api.flat("  Kwiatowa   12 ")).andExpect(status().isCreated());

        api.read("/flats")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(id))
                .andExpect(jsonPath("$[0].name").value("Kwiatowa 12"))
                .andExpect(jsonPath("$[0].link").value("https://example.com/oferta"))
                .andExpect(jsonPath("$[0].contact").value("Pan Marek"))
                .andExpect(jsonPath("$[0].notes").value("Wolne od czerwca"))
                .andExpect(jsonPath("$[0].costs.rent").value(2600))
                .andExpect(jsonPath("$[0].costs.administration").value(420))
                .andExpect(jsonPath("$[0].costs.utilities").value(260))
                .andExpect(jsonPath("$[0].costs.deposit").value(2600))
                .andExpect(jsonPath("$[0].costs.commission").value(100))
                .andExpect(jsonPath("$[0].facts.size").value(48.5))
                .andExpect(jsonPath("$[0].facts.rooms").value(3))
                .andExpect(jsonPath("$[0].facts.floor").value(0))
                .andExpect(jsonPath("$[0].facts.commuteMinutes").value(22))
                .andExpect(jsonPath("$[0].amenities", containsInAnyOrder("PETS", "LIFT")))
                .andExpect(jsonPath("$[0].impressions.bright").value(5))
                .andExpect(jsonPath("$[0].impressions.quiet").value(4))
                .andExpect(jsonPath("$[0].impressions.kitchen").value(3))
                .andExpect(jsonPath("$[0].status").value("VISIT"))
                .andExpect(jsonPath("$[0].visitAt").value("2026-12-28T11:00:00"))
                .andExpect(jsonPath("$[0].ratings.mine").value(0))
                .andExpect(jsonPath("$[0].ratings.partner").value(0))
                .andExpect(jsonPath("$[0].photoIds", hasSize(0)))
                .andExpect(jsonPath("$[0].planned").value(false));
    }

    @Test
    void addsAFlatKnowingOnlyItsName() throws Exception {
        String id = UUID.randomUUID().toString();

        api.putJson("/flats/" + id, "{\"name\":\"Lipowa\"}").andExpect(status().isCreated());

        api.read("/flats")
                .andExpect(jsonPath("$[0].status").value("NEW"))
                .andExpect(jsonPath("$[0].costs.rent").value(0))
                .andExpect(jsonPath("$[0].facts.size").value(nullValue()))
                .andExpect(jsonPath("$[0].facts.rooms").value(nullValue()))
                .andExpect(jsonPath("$[0].visitAt").value(nullValue()))
                .andExpect(jsonPath("$[0].amenities", hasSize(0)))
                .andExpect(jsonPath("$[0].impressions.quiet").value(3));
    }

    @Test
    void replacesAFlatAndShowsTheNewestFirst() throws Exception {
        String first = api.addFlat("Pierwsze");
        api.addFlat("Drugie");

        api.putJson("/flats/" + first, "{\"name\":\"Pierwsze po zmianie\"}").andExpect(status().isOk());

        api.read("/flats").andExpect(jsonPath("$[*].name", contains("Drugie", "Pierwsze po zmianie")));
    }

    @Test
    void changesOnlyTheSentFields() throws Exception {
        String id = api.addFlat("Kwiatowa 12");

        api.patchJson("/flats/" + id, "{\"status\":\"SEEN\"}").andExpect(status().isNoContent());
        api.patchJson("/flats/" + id, "{\"notes\":\"Okna na wschód\"}").andExpect(status().isNoContent());

        api.read("/flats")
                .andExpect(jsonPath("$[0].status").value("SEEN"))
                .andExpect(jsonPath("$[0].notes").value("Okna na wschód"))
                .andExpect(jsonPath("$[0].visitAt").value("2026-12-28T11:00:00"))
                .andExpect(jsonPath("$[0].costs.rent").value(2600));
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            value = {
                "{\"name\":\"  \"}|flat.validation.name",
                "{\"name\":\"A\",\"link\":\"javascript:alert(1)\"}|flat.validation.link",
                "{\"name\":\"A\",\"costs\":{\"rent\":-1}}|flat.validation.costs",
                "{\"name\":\"A\",\"facts\":{\"size\":0}}|flat.validation.facts",
                "{\"name\":\"A\",\"facts\":{\"floor\":200}}|flat.validation.facts",
                "{\"name\":\"A\",\"impressions\":{\"bright\":6,\"quiet\":1,\"kitchen\":1}}|flat.validation.impressions",
                "{\"name\":\"A\",\"status\":\"BOUGHT\"}|flat.validation.request"
            })
    void refusesWhatCannotBeTrue(String json, String messageKey) throws Exception {
        api.putJson("/flats/" + UUID.randomUUID(), json)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value(messageKey));
        api.read("/flats").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void doesNotKnowAFlatThatWasNeverAdded() throws Exception {
        String path = "/flats/" + UUID.randomUUID();

        api.patchJson(path, "{\"status\":\"SEEN\"}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.messageKey").value("flat.notFound"));
        api.putJson(path + "/rating", "{\"stars\":3}").andExpect(status().isNotFound());
        api.putJson(path + "/checks/DAMP", "{\"answer\":\"GOOD\"}").andExpect(status().isNotFound());
        api.putJson(path + "/plan", api.layout(0)).andExpect(status().isNotFound());
        api.putFile(path + "/photos/" + UUID.randomUUID(), api.jpeg()).andExpect(status().isNotFound());
    }

    @Test
    void ratesAFlatWithStars() throws Exception {
        String id = api.addFlat("Kwiatowa 12");

        api.putJson("/flats/" + id + "/rating", "{\"stars\":3}").andExpect(status().isNoContent());
        api.putJson("/flats/" + id + "/rating", "{\"stars\":5}").andExpect(status().isNoContent());
        api.putJson("/flats/" + id + "/rating", "{\"stars\":6}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("flat.validation.rating"));

        api.read("/flats")
                .andExpect(jsonPath("$[0].ratings.mine").value(5))
                .andExpect(jsonPath("$[0].ratings.partner").value(0));
    }

    @Test
    void remembersWhatWasCheckedDuringTheVisit() throws Exception {
        String id = api.addFlat("Kwiatowa 12");

        api.putJson("/flats/" + id + "/checks/DAMP", "{\"answer\":\"GOOD\"}").andExpect(status().isNoContent());
        api.putJson("/flats/" + id + "/checks/DAMP", "{\"answer\":\"BAD\"}").andExpect(status().isNoContent());
        api.putJson("/flats/" + id + "/checks/NOISE", "{\"answer\":\"WARNING\"}")
                .andExpect(status().isNoContent());
        api.read("/flats")
                .andExpect(jsonPath("$[0].checks.DAMP").value("BAD"))
                .andExpect(jsonPath("$[0].checks.NOISE").value("WARNING"));

        api.remove("/flats/" + id + "/checks/DAMP").andExpect(status().isNoContent());
        api.read("/flats").andExpect(jsonPath("$[0].checks.DAMP").doesNotExist());
    }

    @Test
    void keepsPhotosInTheOrderTheyWereAdded() throws Exception {
        String id = api.addFlat("Kwiatowa 12");
        String first = api.addPhoto(id);
        String second = api.addPhoto(id);

        api.read("/flats").andExpect(jsonPath("$[0].photoIds", contains(first, second)));
        api.read("/photos/" + first)
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andExpect(content().bytes(api.jpeg()));

        api.remove("/photos/" + first).andExpect(status().isNoContent());
        api.read("/photos/" + first).andExpect(status().isNotFound());
        api.read("/flats").andExpect(jsonPath("$[0].photoIds", contains(second)));
    }

    @Test
    void refusesAFileThatIsNotAPhoto() throws Exception {
        String id = api.addFlat("Kwiatowa 12");

        api.putFile("/flats/" + id + "/photos/" + UUID.randomUUID(), "<svg/>".getBytes())
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("flat.photo.kind"));
        api.putFile("/flats/" + id + "/photos/" + UUID.randomUUID(), jpegOf(3_000_001))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("flat.photo.size"));
    }

    private byte[] jpegOf(int size) {
        byte[] content = new byte[size];
        System.arraycopy(api.jpeg(), 0, content, 0, 3);
        return content;
    }

    @Test
    void keepsTheDrawnPlanAndTheFloorPlanUnderIt() throws Exception {
        String id = api.addFlat("Kwiatowa 12");
        api.read("/flats/" + id + "/plan")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.revision").value(0))
                .andExpect(jsonPath("$.layout.rooms", hasSize(0)));

        api.putJson("/flats/" + id + "/plan", api.layout(0))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.revision").value(1));

        api.read("/flats/" + id + "/plan")
                .andExpect(jsonPath("$.layout.rooms[0].name").value("Salon"))
                .andExpect(jsonPath("$.layout.rooms[0].area.width").value(480))
                .andExpect(jsonPath("$.layout.openings[0].span.direction").value("HORIZONTAL"))
                .andExpect(jsonPath("$.layout.items[0].place.rotation").value(90));
        api.read("/flats").andExpect(jsonPath("$[0].planned").value(true));

        String floorPlan = UUID.randomUUID().toString();
        api.putFile("/flats/" + id + "/photos/" + floorPlan + "?purpose=FLOOR_PLAN", api.jpeg())
                .andExpect(status().isNoContent());
        api.read("/photos/" + floorPlan).andExpect(status().isOk());
        api.read("/flats").andExpect(jsonPath("$[0].photoIds", hasSize(0)));
    }

    @Test
    void doesNotOverwriteAPlanTheOtherPersonChanged() throws Exception {
        String id = api.addFlat("Kwiatowa 12");
        api.putJson("/flats/" + id + "/plan", api.layout(0)).andExpect(status().isOk());

        api.putJson("/flats/" + id + "/plan", api.layout(0))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("flat.plan.changedElsewhere"));
        api.putJson("/flats/" + id + "/plan", api.layout(1)).andExpect(status().isOk());
    }

    @Test
    void refusesFurnitureOfImpossibleSize() throws Exception {
        String id = api.addFlat("Kwiatowa 12");
        String tooWide = api.layout(0).replace("\"width\":200", "\"width\":0");
        String unknownColor = api.layout(0).replace("#5b7fc4", "red;}");

        api.putJson("/flats/" + id + "/plan", tooWide).andExpect(status().isBadRequest());
        api.putJson("/flats/" + id + "/plan", unknownColor).andExpect(status().isBadRequest());
    }

    @Test
    void movesAFlatToTheTrashAndBack() throws Exception {
        String id = api.addFlat("Kwiatowa 12");
        String photo = api.addPhoto(id);

        api.putEmpty("/trash/" + id).andExpect(status().isNoContent());
        api.read("/flats").andExpect(jsonPath("$", hasSize(0)));
        api.read("/trash")
                .andExpect(jsonPath("$[0].id").value(id))
                .andExpect(jsonPath("$[0].name").value("Kwiatowa 12"));

        api.remove("/trash/" + id).andExpect(status().isNoContent());
        api.read("/flats").andExpect(jsonPath("$[0].photoIds", contains(photo)));

        api.putEmpty("/trash/" + id).andExpect(status().isNoContent());
        api.remove("/trash").andExpect(status().isNoContent());
        api.read("/trash").andExpect(jsonPath("$", hasSize(0)));
        api.read("/photos/" + photo).andExpect(status().isNotFound());
    }

    @Test
    void keepsOwnFurniture() throws Exception {
        String path = "/own-furniture/" + UUID.randomUUID();
        String chest = "{\"name\":\"Komoda po babci\",\"look\":\"ell\",\"color\":\"#c9744f\","
                + "\"size\":{\"width\":110,\"depth\":60,\"height\":80}}";

        api.putJson(path, chest).andExpect(status().isCreated());
        api.putJson(path, chest.replace("110", "120")).andExpect(status().isOk());
        api.putJson("/own-furniture/" + UUID.randomUUID(), chest.replace("Komoda po babci", " "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("flat.validation.furniture"));

        api.read("/own-furniture")
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Komoda po babci"))
                .andExpect(jsonPath("$[0].size.width").value(120));
        api.remove(path).andExpect(status().isNoContent());
        api.read("/own-furniture").andExpect(jsonPath("$", hasSize(0)));
    }
}
