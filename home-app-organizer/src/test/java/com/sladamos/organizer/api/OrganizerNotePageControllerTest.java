package com.sladamos.organizer.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sladamos.HomeApp;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(classes = HomeApp.class)
@AutoConfigureMockMvc
class OrganizerNotePageControllerTest {

    private static final byte[] PHOTO = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 1, 2};

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private OrganizerApiClient api;

    @BeforeEach
    void startEmpty() {
        jdbcTemplate.update("DELETE FROM organizer.note_page");
        api = new OrganizerApiClient(mockMvc);
    }

    @Test
    void addsAnEmptyPageAndWritesIt() throws Exception {
        String page = api.addNotePage("Kafka", null);

        api.read("/note-pages")
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Kafka"))
                .andExpect(jsonPath("$[0].pinned").value(false))
                .andExpect(jsonPath("$[0].parentId").doesNotExist());
        api.read("/note-pages/" + page + "/content")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.revision").value(0))
                .andExpect(jsonPath("$.document").value(containsString("\"doc\"")));

        api.writeNotePage(page, "Kafka i partycje", "Kolejność", 0)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.revision").value(1));

        api.read("/note-pages").andExpect(jsonPath("$[0].title").value("Kafka i partycje"));
        api.read("/note-pages/" + page + "/content")
                .andExpect(jsonPath("$.title").value("Kafka i partycje"))
                .andExpect(jsonPath("$.document").value(containsString("Kolejność")))
                .andExpect(jsonPath("$.revision").value(1));
    }

    @Test
    void addingTheSamePageAgainChangesNothing() throws Exception {
        String page = api.addNotePage("Kafka", null);
        api.writeNotePage(page, "Kafka", "Treść", 0);

        api.putJson("/note-pages/" + page, "{\"title\":\"Inna\"}").andExpect(status().isOk());

        api.read("/note-pages/" + page + "/content")
                .andExpect(jsonPath("$.title").value("Kafka"))
                .andExpect(jsonPath("$.document").value(containsString("Treść")));
    }

    @Test
    void aPageMayHaveNoTitle() throws Exception {
        String page = api.addNotePage("", null);

        api.read("/note-pages").andExpect(jsonPath("$[0].title").value(""));
        api.writeNotePage(page, "a".repeat(201), "", 0)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("organizer.validation.pageTitle"));
    }

    @Test
    void doesNotOverwriteTextChangedElsewhere() throws Exception {
        String page = api.addNotePage("Kafka", null);
        api.writeNotePage(page, "Kafka", "Pierwszy komputer", 0).andExpect(status().isOk());

        api.writeNotePage(page, "Kafka", "Drugi komputer", 0)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("organizer.page.changedElsewhere"));
        api.read("/note-pages/" + page + "/content")
                .andExpect(jsonPath("$.document").value(containsString("Pierwszy komputer")));

        api.writeNotePage(page, "Kafka", "Pierwszy komputer", 0)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.revision").value(1));
    }

    @Test
    void refusesAWrongDocumentAndAnUnknownPage() throws Exception {
        String page = api.addNotePage("Kafka", null);

        api.putJson("/note-pages/" + page + "/content", "{\"title\":\"A\",\"document\":\"<p>\",\"revision\":0}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("organizer.validation.pageDocument"));
        api.writeNotePage(UUID.randomUUID().toString(), "A", "a", 0).andExpect(status().isNotFound());
        api.read("/note-pages/" + UUID.randomUUID() + "/content").andExpect(status().isNotFound());
        api.putJson("/note-pages/" + UUID.randomUUID(), "{\"parentId\":\"" + UUID.randomUUID() + "\"}")
                .andExpect(status().isNotFound());
    }

    @Test
    void movesPagesInTheTree() throws Exception {
        String flat = api.addNotePage("Mieszkanie", null);
        String study = api.addNotePage("Nauka", null);
        String gifts = api.addNotePage("Prezenty", null);

        api.moveNotePage(gifts, null, flat).andExpect(status().isNoContent());
        api.read("/note-pages")
                .andExpect(jsonPath("$[0].title").value("Prezenty"))
                .andExpect(jsonPath("$[1].title").value("Mieszkanie"));

        api.moveNotePage(study, flat, null).andExpect(status().isNoContent());
        api.read("/note-pages")
                .andExpect(jsonPath("$[?(@.title=='Nauka')].parentId").value(flat));
        api.moveNotePage(flat, study, null)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("organizer.page.insideItself"));
        api.moveNotePage(flat, UUID.randomUUID().toString(), null).andExpect(status().isNotFound());
    }

    @Test
    void pinsAndUnpinsAPage() throws Exception {
        String page = api.addNotePage("Kafka", null);

        api.putJson("/note-pages/" + page + "/pin", "").andExpect(status().isNoContent());
        api.writeNotePage(page, "Kafka", "Treść", 0);
        api.read("/note-pages").andExpect(jsonPath("$[0].pinned").value(true));

        api.remove("/note-pages/" + page + "/pin").andExpect(status().isNoContent());
        api.read("/note-pages").andExpect(jsonPath("$[0].pinned").value(false));
    }

    @Test
    void goesToTheTrashWithSubpagesAndComesBack() throws Exception {
        String flat = api.addNotePage("Mieszkanie", null);
        String viewing = api.addNotePage("Oględziny", flat);
        api.writeNotePage(viewing, "Oględziny", "Winda", 0);

        api.trashNotePage(flat).andExpect(status().isNoContent());

        api.read("/note-pages").andExpect(jsonPath("$", hasSize(0)));
        api.read("/note-page-trash")
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Mieszkanie"))
                .andExpect(jsonPath("$[0].subpages").value(1))
                .andExpect(jsonPath("$[0].purgedOn").exists());
        api.read("/note-search?text=winda").andExpect(jsonPath("$", hasSize(0)));
        api.writeNotePage(viewing, "Oględziny", "Zmiana", 1)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("organizer.page.inTrash"));
        api.putJson("/note-pages/" + UUID.randomUUID(), "{\"parentId\":\"" + flat + "\"}")
                .andExpect(status().isUnprocessableContent());

        api.remove("/note-page-trash/" + flat).andExpect(status().isNoContent());
        api.read("/note-pages").andExpect(jsonPath("$", hasSize(2)));
        api.read("/note-pages/" + viewing + "/content")
                .andExpect(jsonPath("$.document").value(containsString("Winda")));
    }

    @Test
    void aSubpageComesBackWithoutItsParentStillInTheTrash() throws Exception {
        String flat = api.addNotePage("Mieszkanie", null);
        String viewing = api.addNotePage("Oględziny", flat);
        api.trashNotePage(viewing);
        api.trashNotePage(flat);
        api.read("/note-page-trash").andExpect(jsonPath("$", hasSize(2)));

        api.remove("/note-page-trash/" + viewing).andExpect(status().isNoContent());

        api.read("/note-pages")
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Oględziny"))
                .andExpect(jsonPath("$[0].parentId").doesNotExist());
        api.remove("/note-page-trash").andExpect(status().isNoContent());
        api.read("/note-page-trash").andExpect(jsonPath("$", hasSize(0)));
        api.read("/note-pages").andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void emptiesTheTrashWithAPageAndItsSubpageTrashedOneByOne() throws Exception {
        String flat = api.addNotePage("Mieszkanie", null);
        String viewing = api.addNotePage("Oględziny", flat);
        api.trashNotePage(viewing);
        api.trashNotePage(flat);

        api.remove("/note-page-trash").andExpect(status().isNoContent());

        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM organizer.note_page_content", Integer.class))
                .isZero();
    }

    @Test
    void searchesTitlesAndTextOfAllPages() throws Exception {
        String bath = api.addNotePage("Remont", null);
        api.writeNotePage(bath, "Remont", "Płytki do ŁAZIENKI 100%", 0);
        api.addNotePage("Łazienka", null);
        api.addNotePage("Kafka", null);

        api.read("/note-search?text=łazienk")
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].excerpt").value(""))
                .andExpect(jsonPath("$[1].id").value(bath))
                .andExpect(jsonPath("$[1].excerpt").value("Płytki do ŁAZIENKI 100%"));
        api.read("/note-search?text=lazienk").andExpect(jsonPath("$", hasSize(2)));
        api.read("/note-search?text={text}", "100%").andExpect(jsonPath("$", hasSize(1)));
        api.read("/note-search?text={text}", "%").andExpect(jsonPath("$", hasSize(1)));
        api.read("/note-search?text={text}", "  ").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void keepsPicturesAndTellsThatOneIsMissing() throws Exception {
        String path = "/note-pictures/" + UUID.randomUUID();

        api.putFile(path, "a.jpg", PHOTO).andExpect(status().isCreated());
        api.putFile(path, "a.jpg", PHOTO).andExpect(status().isOk());
        api.read(path)
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andExpect(header().string("Cache-Control", containsString("immutable")))
                .andExpect(content().bytes(PHOTO));
        api.read("/note-pictures/" + UUID.randomUUID()).andExpect(status().isNotFound());
        api.putFile("/note-pictures/" + UUID.randomUUID(), "a.jpg", "<svg>".getBytes(StandardCharsets.US_ASCII))
                .andExpect(status().isBadRequest());
    }
}
