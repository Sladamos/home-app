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
import java.nio.file.Path;
import java.util.List;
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
class OrganizerEquipmentControllerTest {

    private static final byte[] PHOTO = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 1, 2};
    private static final byte[] OTHER_PHOTO = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 3, 4};
    private static final Path PHOTOS = Path.of("target", "test-files", "equipment");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private OrganizerApiClient api;

    @BeforeEach
    void startEmpty() {
        jdbcTemplate.update("DELETE FROM organizer.warranty");
        jdbcTemplate.update("DELETE FROM organizer.equipment");
        api = new OrganizerApiClient(mockMvc);
    }

    private String photoPath(String equipmentId, UUID photoId) {
        return "/equipment/" + equipmentId + "/photos/" + photoId;
    }

    private String entryPath(String equipmentId, UUID entryId) {
        return "/equipment/" + equipmentId + "/entries/" + entryId;
    }

    private String entry(String day, String text) {
        return "{\"day\":\"" + day + "\",\"text\":\"" + text + "\"}";
    }

    @Test
    void addsEquipmentAndChangesIt() throws Exception {
        String path = "/equipment/" + UUID.randomUUID();
        String full =
                """
                {"name":" Pralka ","model":"Bosch Serie 6","serialNumber":"FD 0506","boughtOn":"2025-07-14",
                 "description":"Stary wąż w piwnicy","manualLink":"https://example.com/pralka.pdf"}""";

        api.putJson(path, full)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Pralka"))
                .andExpect(jsonPath("$.manual.link").value("https://example.com/pralka.pdf"))
                .andExpect(jsonPath("$.manual.fileName").doesNotExist());
        api.read("/equipment")
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].model").value("Bosch Serie 6"))
                .andExpect(jsonPath("$[0].serialNumber").value("FD 0506"))
                .andExpect(jsonPath("$[0].boughtOn").value("2025-07-14"))
                .andExpect(jsonPath("$[0].description").value("Stary wąż w piwnicy"))
                .andExpect(jsonPath("$[0].entries", hasSize(0)));

        api.putJson(path, "{\"name\":\"Pralka w łazience\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Pralka w łazience"))
                .andExpect(jsonPath("$.model").value(""))
                .andExpect(jsonPath("$.boughtOn").doesNotExist())
                .andExpect(jsonPath("$.manual.link").doesNotExist());
    }

    @Test
    void refusesWrongValues() throws Exception {
        String path = "/equipment/" + UUID.randomUUID();

        api.putJson(path, "{\"name\":\" \"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("organizer.validation.equipmentName"));
        api.putJson(path, "{\"name\":\"A\",\"model\":\"" + "m".repeat(201) + "\"}")
                .andExpect(jsonPath("$.messageKey").value("organizer.validation.equipmentModel"));
        api.putJson(path, "{\"name\":\"A\",\"serialNumber\":\"" + "m".repeat(201) + "\"}")
                .andExpect(jsonPath("$.messageKey").value("organizer.validation.serialNumber"));
        for (String link : List.of("instrukcja.pdf", "ftp://example.com/a.pdf", "file:///C:/a.pdf", "https://")) {
            api.putJson(path, "{\"name\":\"A\",\"manualLink\":\"" + link + "\"}")
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.messageKey").value("organizer.validation.manualLink"));
        }
        api.read("/equipment").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void keepsDatedEntriesFromTheNewest() throws Exception {
        String washer = api.addEquipment("Pralka");
        UUID older = UUID.randomUUID();
        api.putJson(entryPath(washer, older), entry("2026-05-03", "Uszczelka, pasuje 11037577"))
                .andExpect(status().isCreated());
        api.putJson(entryPath(washer, UUID.randomUUID()), entry("2026-11-22", "Filtr"))
                .andExpect(status().isCreated());

        api.read("/equipment")
                .andExpect(jsonPath("$[0].entries", hasSize(2)))
                .andExpect(jsonPath("$[0].entries[0].text").value("Filtr"))
                .andExpect(jsonPath("$[0].entries[1].day").value("2026-05-03"));

        api.putJson(entryPath(washer, older), entry("2026-12-01", "Uszczelka")).andExpect(status().isOk());
        api.read("/equipment").andExpect(jsonPath("$[0].entries[0].text").value("Uszczelka"));

        api.remove(entryPath(washer, older)).andExpect(status().isNoContent());
        api.remove(entryPath(washer, older)).andExpect(status().isNoContent());
        api.read("/equipment").andExpect(jsonPath("$[0].entries", hasSize(1)));
    }

    @Test
    void refusesEmptyEntriesAndEntriesOfOtherEquipment() throws Exception {
        String washer = api.addEquipment("Pralka");
        String bike = api.addEquipment("Rower");
        UUID entryId = UUID.randomUUID();

        api.putJson(entryPath(washer, entryId), entry("2026-05-03", " "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("organizer.validation.entryText"));
        api.putJson(entryPath(washer, entryId), "{\"text\":\"Filtr\"}")
                .andExpect(jsonPath("$.messageKey").value("organizer.validation.entryDay"));
        api.putJson(entryPath(UUID.randomUUID().toString(), entryId), entry("2026-05-03", "Filtr"))
                .andExpect(status().isNotFound());

        api.putJson(entryPath(washer, entryId), entry("2026-05-03", "Filtr")).andExpect(status().isCreated());
        api.putJson(entryPath(bike, entryId), entry("2026-05-03", "Filtr"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("organizer.entry.otherEquipment"));
        api.remove(entryPath(bike, entryId)).andExpect(status().isUnprocessableContent());
    }

    @Test
    void keepsOnePhotoAndForgetsTheReplacedOne() throws Exception {
        String washer = api.addEquipment("Pralka");
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();

        api.putFile(photoPath(washer, first), "a.jpg", PHOTO).andExpect(status().isCreated());
        api.putFile(photoPath(washer, first), "a.jpg", PHOTO).andExpect(status().isOk());
        api.read(photoPath(washer, first))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andExpect(header().string("Cache-Control", containsString("immutable")))
                .andExpect(content().bytes(PHOTO));

        api.putFile(photoPath(washer, second), "b.jpg", OTHER_PHOTO).andExpect(status().isCreated());
        api.read("/equipment").andExpect(jsonPath("$[0].photoId").value(second.toString()));
        api.read(photoPath(washer, first)).andExpect(status().isNotFound());
        assertThat(PHOTOS.resolve(first + ".jpg")).doesNotExist();
        assertThat(PHOTOS.resolve(second + ".jpg")).hasBinaryContent(OTHER_PHOTO);

        api.remove(photoPath(washer, first)).andExpect(status().isNoContent());
        api.read("/equipment").andExpect(jsonPath("$[0].photoId").value(second.toString()));
        api.remove(photoPath(washer, second)).andExpect(status().isNoContent());
        api.read("/equipment").andExpect(jsonPath("$[0].photoId").doesNotExist());
        assertThat(PHOTOS.resolve(second + ".jpg")).doesNotExist();
    }

    @Test
    void keepsThePhotoWhenDetailsChange() throws Exception {
        String washer = api.addEquipment("Pralka");
        UUID photo = UUID.randomUUID();
        api.putFile(photoPath(washer, photo), "a.jpg", PHOTO);

        api.putJson("/equipment/" + washer, "{\"name\":\"Suszarka\"}").andExpect(status().isOk());

        api.read("/equipment").andExpect(jsonPath("$[0].photoId").value(photo.toString()));
    }

    @Test
    void acceptsOnlyPhotosAsAPhoto() throws Exception {
        String washer = api.addEquipment("Pralka");

        api.putFile(photoPath(washer, UUID.randomUUID()), "a.jpg", "%PDF-1.7".getBytes(StandardCharsets.US_ASCII))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("organizer.validation.equipmentPhoto"));
    }

    @Test
    void waitsInTheTrashWhileItsWarrantiesStay() throws Exception {
        String washer = api.addEquipment("Pralka");
        UUID photo = UUID.randomUUID();
        api.putFile(photoPath(washer, photo), "a.jpg", PHOTO);
        api.putJson(entryPath(washer, UUID.randomUUID()), entry("2026-05-03", "Filtr"));
        String warranty = api.addWarranty("Pralka Bosch", "2030-07-14");
        api.pinWarranties(washer, warranty).andExpect(status().isNoContent());

        api.trashEquipment(washer).andExpect(status().isNoContent());

        api.read("/equipment").andExpect(jsonPath("$", hasSize(0)));
        api.read("/equipment-trash")
                .andExpect(jsonPath("$[0].name").value("Pralka"))
                .andExpect(jsonPath("$[0].purgedOn").exists());
        api.read("/warranties").andExpect(jsonPath("$", hasSize(1)));
        api.putJson("/equipment/" + washer, "{\"name\":\"Inna\"}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("organizer.equipment.inTrash"));

        api.remove("/equipment-trash/" + washer).andExpect(status().isNoContent());
        api.read("/equipment")
                .andExpect(jsonPath("$[0].entries", hasSize(1)))
                .andExpect(jsonPath("$[0].photoId").value(photo.toString()));
        api.read("/warranties").andExpect(jsonPath("$[0].equipmentId").value(washer));

        api.trashEquipment(washer);
        api.remove("/equipment-trash").andExpect(status().isNoContent());
        api.read("/equipment-trash").andExpect(jsonPath("$", hasSize(0)));
        api.read("/warranties")
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].equipmentId").doesNotExist());
        assertThat(PHOTOS.resolve(photo + ".jpg")).doesNotExist();
    }

    @Test
    void pinsAndUnpinsWarranties() throws Exception {
        String washer = api.addEquipment("Pralka");
        String bike = api.addEquipment("Rower");
        String first = api.addWarranty("Pralka Bosch", "2030-07-14");
        String second = api.addWarranty("Przedłużona", "2032-07-14");

        api.pinWarranties(washer, first, second).andExpect(status().isNoContent());
        api.read("/warranties")
                .andExpect(jsonPath("$[0].equipmentId").value(washer))
                .andExpect(jsonPath("$[1].equipmentId").value(washer));

        api.pinWarranties(bike, second).andExpect(status().isNoContent());
        api.pinWarranties(washer).andExpect(status().isNoContent());
        api.read("/warranties")
                .andExpect(jsonPath("$[0].equipmentId").doesNotExist())
                .andExpect(jsonPath("$[1].equipmentId").value(bike));
        api.pinWarranties(UUID.randomUUID().toString(), first).andExpect(status().isNotFound());
        api.putJson("/equipment/" + washer + "/warranties", "{}").andExpect(status().isBadRequest());
    }

    @Test
    void aWarrantyChoosesItsEquipment() throws Exception {
        String washer = api.addEquipment("Pralka");
        String path = "/warranties/" + UUID.randomUUID();
        String pinned = "{\"name\":\"Pralka\",\"validUntil\":\"2030-07-14\",\"equipmentId\":\"" + washer + "\"}";

        api.putJson(path, pinned)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.equipmentId").value(washer));
        api.putJson(path, api.warranty("Pralka", "2030-07-14"))
                .andExpect(jsonPath("$.equipmentId").doesNotExist());
        api.putJson(path, pinned.replace(washer, UUID.randomUUID().toString()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.messageKey").value("organizer.equipment.notFound"));
    }
}
