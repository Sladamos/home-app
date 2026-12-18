package com.sladamos.organizer.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sladamos.HomeApp;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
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
class OrganizerWarrantyControllerTest {

    private static final byte[] PHOTO = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 1, 2};
    private static final byte[] PDF = "%PDF-1.7 faktura".getBytes(StandardCharsets.US_ASCII);
    private static final Path FILES = Path.of("target", "test-files", "proofs");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private OrganizerApiClient api;

    @BeforeEach
    void startEmpty() {
        jdbcTemplate.update("DELETE FROM organizer.warranty");
        api = new OrganizerApiClient(mockMvc);
    }

    private String proofPath(String warrantyId, UUID proofId) {
        return "/warranties/" + warrantyId + "/proofs/" + proofId;
    }

    private UUID addProof(String warrantyId, String name, byte[] content) throws Exception {
        UUID proofId = UUID.randomUUID();
        api.putFile(proofPath(warrantyId, proofId), name, content).andExpect(status().isCreated());
        return proofId;
    }

    @Test
    void addsAWarrantyWithItsReminderDay() throws Exception {
        String id = UUID.randomUUID().toString();

        api.putJson(
                        "/warranties/" + id,
                        """
                {"name":"Słuchawki","shop":"RTV Euro AGD","description":"S/N 5012887","boughtOn":"2025-01-05",
                 "validUntil":"2027-01-05","reminder":{"beforeCount":1,"beforeUnit":"MONTH"}}""")
                .andExpect(status().isCreated());

        api.read("/warranties")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(id))
                .andExpect(jsonPath("$[0].name").value("Słuchawki"))
                .andExpect(jsonPath("$[0].shop").value("RTV Euro AGD"))
                .andExpect(jsonPath("$[0].description").value("S/N 5012887"))
                .andExpect(jsonPath("$[0].boughtOn").value("2025-01-05"))
                .andExpect(jsonPath("$[0].validUntil").value("2027-01-05"))
                .andExpect(jsonPath("$[0].reminder.beforeCount").value(1))
                .andExpect(jsonPath("$[0].reminder.beforeUnit").value("MONTH"))
                .andExpect(jsonPath("$[0].reminder.day").value("2026-12-05"))
                .andExpect(jsonPath("$[0].proofs", hasSize(0)));
    }

    @Test
    void replacesAWarrantyAndKeepsItsProofs() throws Exception {
        String id = api.addWarranty("Pralka", "2030-07-14");
        addProof(id, "paragon.jpg", PHOTO);

        api.putJson("/warranties/" + id, api.warranty("Pralka Bosch", "2031-07-14"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Pralka Bosch"))
                .andExpect(jsonPath("$.validUntil").value("2031-07-14"))
                .andExpect(jsonPath("$.proofs", hasSize(1)));
    }

    @Test
    void refusesAWarrantyWithoutANameOrAnEnd() throws Exception {
        String path = "/warranties/" + UUID.randomUUID();

        api.putJson(path, api.warranty(" ", "2030-07-14"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("organizer.validation.warrantyName"));
        api.putJson(path, "{\"name\":\"Pralka\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("organizer.validation.validUntil"));
        api.putJson(path, "{\"name\":\"Pralka\",\"validUntil\":\"2030-07-14\",\"reminder\":{}}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("organizer.validation.reminder"));
        api.read("/warranties").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void givesBackAPhotoAndAPdfInTheOrderTheyWereAdded() throws Exception {
        String id = api.addWarranty("Pralka", "2030-07-14");
        UUID photo = addProof(id, "paragon.jpg", PHOTO);
        UUID pdf = addProof(id, "faktura żółta.pdf", PDF);

        api.read(proofPath(id, photo))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("Cache-Control", containsString("immutable")))
                .andExpect(content().bytes(PHOTO));
        api.read(proofPath(id, pdf))
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string("Content-Disposition", startsWith("inline;")))
                .andExpect(content().bytes(PDF));
        api.read("/warranties")
                .andExpect(jsonPath("$[0].proofs[0].kind").value("JPEG"))
                .andExpect(jsonPath("$[0].proofs[1].kind").value("PDF"))
                .andExpect(jsonPath("$[0].proofs[1].name").value("faktura żółta.pdf"));
    }

    @Test
    void storesAProofOnceWhenItIsSentAgain() throws Exception {
        String id = api.addWarranty("Pralka", "2030-07-14");
        UUID proof = addProof(id, "paragon.jpg", PHOTO);

        api.putFile(proofPath(id, proof), "paragon.jpg", PHOTO).andExpect(status().isOk());

        api.read("/warranties").andExpect(jsonPath("$[0].proofs", hasSize(1)));
    }

    @Test
    void refusesAProofOfAnotherKindOrWithoutAWarranty() throws Exception {
        String id = api.addWarranty("Pralka", "2030-07-14");

        api.putFile(proofPath(id, UUID.randomUUID()), "strona.html", "<html>".getBytes(StandardCharsets.US_ASCII))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("organizer.validation.proofKind"));
        api.putFile(proofPath(UUID.randomUUID().toString(), UUID.randomUUID()), "paragon.jpg", PHOTO)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.messageKey").value("organizer.warranty.notFound"));
    }

    @Test
    void doesNotTouchAProofThroughAnotherWarranty() throws Exception {
        String owner = api.addWarranty("Pralka", "2030-07-14");
        String other = api.addWarranty("Telefon", "2027-03-02");
        UUID proof = addProof(owner, "paragon.jpg", PHOTO);

        api.read(proofPath(other, proof)).andExpect(status().isNotFound());
        api.putFile(proofPath(other, proof), "paragon.jpg", PHOTO).andExpect(status().isUnprocessableContent());
        api.remove(proofPath(other, proof)).andExpect(status().isUnprocessableContent());

        api.read(proofPath(owner, proof)).andExpect(status().isOk());
    }

    @Test
    void removesAProofWithItsFile() throws Exception {
        String id = api.addWarranty("Pralka", "2030-07-14");
        UUID proof = addProof(id, "paragon.jpg", PHOTO);
        assertThat(FILES.resolve(proof + ".jpg")).exists();

        api.remove(proofPath(id, proof)).andExpect(status().isNoContent());
        api.remove(proofPath(id, proof)).andExpect(status().isNoContent());

        assertThat(FILES.resolve(proof + ".jpg")).doesNotExist();
        api.read("/warranties").andExpect(jsonPath("$[0].proofs", hasSize(0)));
    }

    @Test
    void waitsInTheTrashWithItsProofsAndComesBack() throws Exception {
        String id = api.addWarranty("Pralka", "2030-07-14");
        UUID proof = addProof(id, "paragon.jpg", PHOTO);

        api.trashWarranty(id).andExpect(status().isNoContent());

        api.read("/warranties").andExpect(jsonPath("$", hasSize(0)));
        api.read("/warranty-trash").andExpect(jsonPath("$[0].name").value("Pralka"));
        api.putJson("/warranties/" + id, api.warranty("Inna", "2030-07-14"))
                .andExpect(status().isUnprocessableContent());
        api.putFile(proofPath(id, UUID.randomUUID()), "a.jpg", PHOTO).andExpect(status().isUnprocessableContent());
        api.remove("/warranty-trash/" + id).andExpect(status().isNoContent());
        api.read("/warranty-trash").andExpect(jsonPath("$", hasSize(0)));
        api.read(proofPath(id, proof)).andExpect(status().isOk());
    }

    @Test
    void forgetsTrashedWarrantiesAndTheirFilesForGood() throws Exception {
        String kept = api.addWarranty("Telefon", "2027-03-02");
        String id = api.addWarranty("Pralka", "2030-07-14");
        UUID proof = addProof(id, "faktura.pdf", PDF);
        api.trashWarranty(id);

        api.remove("/warranty-trash").andExpect(status().isNoContent());

        assertThat(FILES.resolve(proof + ".pdf")).doesNotExist();
        api.read("/warranty-trash").andExpect(jsonPath("$", hasSize(0)));
        api.read("/warranties")
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(kept));
    }
}
