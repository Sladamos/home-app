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
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(classes = HomeApp.class)
@AutoConfigureMockMvc
class OrganizerBackupControllerTest {

    private static final Path BACKUP_FOLDER = Path.of("target", "test-backups");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private OrganizerApiClient api;

    @BeforeEach
    void startEmpty() {
        jdbcTemplate.update("DELETE FROM organizer.task");
        jdbcTemplate.update("DELETE FROM organizer.warranty");
        jdbcTemplate.update("DELETE FROM organizer.equipment");
        api = new OrganizerApiClient(mockMvc);
    }

    @Test
    void bringsBackTasksTheirHistoryAndSettings() throws Exception {
        String done = api.addTask(api.oneOff("Kurtka", "2026-11-12"));
        String completionId = UUID.randomUUID().toString();
        api.putJson("/tasks/" + done + "/completions/" + completionId, api.completion("2026-12-17", "SCHEDULE"));
        api.patchJson("/tasks/" + done + "/completions/" + completionId, "{\"forgotten\":true}");
        String recurring =
                api.addTask(api.recurring("Prąd", "2026-12-15", "FIXED", "\"everyCount\":2,\"everyUnit\":\"MONTH\""));
        api.putJson("/tasks/" + recurring + "/due", "{\"date\":\"2026-12-19\",\"scope\":\"ONCE\"}");
        String trashed = api.addTask(api.oneOff("W koszu", null));
        api.trash(trashed);
        byte[] backup = api.read("/backup")
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", startsWith("attachment; filename=\"organizer-")))
                .andReturn()
                .getResponse()
                .getContentAsByteArray();
        api.trash(done);
        api.remove("/trash");
        api.addTask(api.oneOff("Później dodane", null));

        api.restore(backup).andExpect(status().isNoContent());

        api.read("/tasks")
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].title").value("Kurtka"))
                .andExpect(jsonPath("$[0].finished").value(true))
                .andExpect(jsonPath("$[1].due.date").value("2026-12-19"))
                .andExpect(jsonPath("$[1].scheduledOn").value("2026-12-15"));
        api.read("/completions")
                .andExpect(jsonPath("$[0].id").value(completionId))
                .andExpect(jsonPath("$[0].forgotten").value(true));
        api.read("/trash").andExpect(jsonPath("$[0].title").value("W koszu"));
    }

    @Test
    void bringsBackWarrantiesWithTheirProofs() throws Exception {
        String kept = api.addWarranty("Pralka", "2030-07-14");
        String proofPath = "/warranties/" + kept + "/proofs/" + UUID.randomUUID();
        byte[] pdf = "%PDF-1.7 faktura".getBytes(StandardCharsets.US_ASCII);
        api.putFile(proofPath, "faktura.pdf", pdf).andExpect(status().isCreated());
        String trashed = api.addWarranty("Żelazko", "2025-05-06");
        api.trashWarranty(trashed);
        byte[] backup = api.read("/backup").andReturn().getResponse().getContentAsByteArray();
        api.trashWarranty(kept);
        api.remove("/warranty-trash").andExpect(status().isNoContent());
        api.read(proofPath).andExpect(status().isNotFound());
        api.addWarranty("Później dodana", "2030-07-14");

        api.inspect(backup).andExpect(jsonPath("$.warranties").value(2));
        api.restore(backup).andExpect(status().isNoContent());

        api.read("/warranties")
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Pralka"))
                .andExpect(jsonPath("$[0].proofs[0].name").value("faktura.pdf"));
        api.read("/warranty-trash").andExpect(jsonPath("$[0].name").value("Żelazko"));
        api.read(proofPath).andExpect(status().isOk()).andExpect(content().bytes(pdf));
    }

    @Test
    void bringsBackEquipmentWithItsFilesEntriesAndWarranties() throws Exception {
        String washer = api.addEquipment("Pralka");
        String photoPath = "/equipment/" + washer + "/photos/" + UUID.randomUUID();
        String manualPath = "/equipment/" + washer + "/manual";
        byte[] photo = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 1, 2};
        byte[] manual = "%PDF-1.7 instrukcja".getBytes(StandardCharsets.US_ASCII);
        api.putFile(photoPath, "a.jpg", photo).andExpect(status().isCreated());
        api.putFile(manualPath, "Pralka – instrukcja.pdf", manual).andExpect(status().isNoContent());
        String entry = "{\"day\":\"2026-05-03\",\"text\":\"Filtr\"}";
        api.putJson("/equipment/" + washer + "/entries/" + UUID.randomUUID(), entry);
        String warranty = api.addWarranty("Pralka Bosch", "2030-07-14");
        api.pinWarranties(washer, warranty);
        String trashed = api.addEquipment("Stary rower");
        api.trashEquipment(trashed);
        byte[] backup = api.read("/backup").andReturn().getResponse().getContentAsByteArray();
        api.trashEquipment(washer);
        api.remove("/equipment-trash").andExpect(status().isNoContent());
        api.read(manualPath).andExpect(status().isNotFound());

        api.inspect(backup).andExpect(jsonPath("$.equipment").value(2));
        api.restore(backup).andExpect(status().isNoContent());

        api.read("/equipment")
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].entries[0].text").value("Filtr"))
                .andExpect(jsonPath("$[0].manual.fileName").value("Pralka – instrukcja.pdf"));
        api.read(photoPath).andExpect(content().bytes(photo));
        api.read(manualPath).andExpect(content().bytes(manual));
        api.read("/warranties").andExpect(jsonPath("$[0].equipmentId").value(washer));
        api.read("/equipment-trash").andExpect(jsonPath("$[0].name").value("Stary rower"));
    }

    @Test
    void bringsBackStickyNotesInTheirOrder() throws Exception {
        jdbcTemplate.update("DELETE FROM organizer.sticky_note");
        String first = api.addStickyNote("A");
        String second = api.addStickyNote("B");
        api.orderStickyNotes(first, second);
        String trashed = api.addStickyNote("W koszu");
        api.trashStickyNote(trashed);
        byte[] backup = api.read("/backup").andReturn().getResponse().getContentAsByteArray();
        api.trashStickyNote(first);
        api.remove("/sticky-note-trash");
        api.addStickyNote("Później dodana");

        api.inspect(backup).andExpect(jsonPath("$.stickyNotes").value(3));
        api.restore(backup).andExpect(status().isNoContent());

        api.read("/sticky-notes")
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].text").value("A"))
                .andExpect(jsonPath("$[1].text").value("B"));
        api.read("/sticky-note-trash").andExpect(jsonPath("$[0].text").value("W koszu"));
    }

    @Test
    void bringsBackListsInTheirOrder() throws Exception {
        jdbcTemplate.update("DELETE FROM organizer.checklist");
        String archived = api.addChecklist("Mikołajki", "ONE_TIME");
        api.archiveChecklist(archived);
        String kept = api.addChecklist("Na basen", "REUSABLE");
        String slippers = api.addChecklistItem(kept, "Klapki");
        api.addChecklistItem(kept, "Ręcznik");
        api.changeChecklist(kept, "{\"" + slippers + "\":{\"checked\":true}}");
        String trashed = api.addChecklist("W koszu", "ONE_TIME");
        api.trashChecklist(trashed);
        byte[] backup = api.read("/backup").andReturn().getResponse().getContentAsByteArray();
        api.trashChecklist(kept);
        api.remove("/checklist-trash");
        api.addChecklist("Później dodana", "ONE_TIME");

        api.inspect(backup).andExpect(jsonPath("$.checklists").value(3));
        api.restore(backup).andExpect(status().isNoContent());

        api.read("/checklists")
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].name").value("Na basen"))
                .andExpect(jsonPath("$[0].items[0].text").value("Klapki"))
                .andExpect(jsonPath("$[0].items[0].checked").value(true))
                .andExpect(jsonPath("$[0].items[1].checked").value(false))
                .andExpect(jsonPath("$[1].name").value("Mikołajki"))
                .andExpect(jsonPath("$[1].archivedOn").isNotEmpty());
        api.read("/checklist-trash").andExpect(jsonPath("$[0].name").value("W koszu"));
    }

    @Test
    void bringsBackNotePagesWithTheirPictures() throws Exception {
        jdbcTemplate.update("DELETE FROM organizer.note_page");
        String picturePath = "/note-pictures/" + UUID.randomUUID();
        byte[] picture = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 1, 2};
        api.putFile(picturePath, "a.jpg", picture).andExpect(status().isCreated());
        String drawingPath = "/note-drawings/" + UUID.randomUUID();
        String drawing = "{\"strokes\":[{\"shape\":\"LINE\",\"colour\":\"BLUE\",\"width\":6,"
                + "\"points\":[{\"x\":1,\"y\":2},{\"x\":3,\"y\":4}]}]}";
        api.putJson(drawingPath, drawing).andExpect(status().isCreated());
        String flat = api.addNotePage("Mieszkanie", null);
        String viewing = api.addNotePage("Oględziny", flat);
        String first = api.addNotePage("Pierwsza", null);
        api.moveNotePage(first, null, flat);
        api.writeNotePage(viewing, "Oględziny", "Winda", 0);
        String trashed = api.addNotePage("W koszu", null);
        api.trashNotePage(trashed);
        byte[] backup = api.read("/backup").andReturn().getResponse().getContentAsByteArray();
        api.trashNotePage(flat);
        api.remove("/note-page-trash");
        jdbcTemplate.update("DELETE FROM organizer.note_picture");
        jdbcTemplate.update("DELETE FROM organizer.note_drawing");
        api.read(picturePath).andExpect(status().isNotFound());
        api.read(drawingPath).andExpect(status().isNotFound());

        api.inspect(backup).andExpect(jsonPath("$.notePages").value(4));
        api.restore(backup).andExpect(status().isNoContent());

        api.read("/note-pages")
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[?(@.title=='Oględziny')].parentId").value(flat));
        api.read("/note-pages/" + viewing + "/content")
                .andExpect(jsonPath("$.revision").value(1))
                .andExpect(jsonPath("$.document").value(containsString("Winda")));
        api.read("/note-page-trash").andExpect(jsonPath("$[0].title").value("W koszu"));
        api.read(picturePath).andExpect(content().bytes(picture));
        api.read(drawingPath).andExpect(jsonPath("$.strokes[0].points[1].y").value(4.0));
    }

    @Test
    void refusesABackupWhoseFilesAreNotPhotosNorPdfs() throws Exception {
        String warranty = api.addWarranty("Pralka", "2030-07-14");
        byte[] pdf = "%PDF-1.7 faktura".getBytes(StandardCharsets.US_ASCII);
        api.putFile("/warranties/" + warranty + "/proofs/" + UUID.randomUUID(), "faktura.pdf", pdf);
        byte[] backup = api.read("/backup").andReturn().getResponse().getContentAsByteArray();
        byte[] damaged = withProofs(backup, "not a pdf".getBytes(StandardCharsets.US_ASCII));

        api.restore(damaged)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("organizer.backup.format"));
        api.restore(new byte[] {'P', 'K', 3, 4, 0}).andExpect(status().isUnprocessableContent());
    }

    @Test
    void bringsBackRemindersByTheClockAndQuietHours() throws Exception {
        String reminder = "{\"beforeCount\":0,\"beforeUnit\":\"DAY\",\"beforeMinutes\":90,\"repeatEveryMinutes\":15}";
        String id = api.addTask(api.reminded("{\"date\":\"2026-12-18\",\"time\":\"16:00\"}", reminder));
        String quiet = "{\"reminderHour\":\"08:00\",\"desktopNotices\":true,"
                + "\"quietHours\":{\"on\":false,\"from\":\"23:00\",\"to\":\"07:00\"}}";
        api.putJson("/settings", quiet);
        byte[] backup = api.read("/backup").andReturn().getResponse().getContentAsByteArray();
        api.trash(id);
        api.putJson("/settings", quiet.replace("23:00", "22:00").replace("07:00", "08:00"));

        api.restore(backup).andExpect(status().isNoContent());

        api.read("/tasks")
                .andExpect(jsonPath("$[0].reminder.beforeMinutes").value(90))
                .andExpect(jsonPath("$[0].reminder.repeatEveryMinutes").value(15));
        api.read("/settings")
                .andExpect(jsonPath("$.quietHours.on").value(false))
                .andExpect(jsonPath("$.quietHours.from").value("23:00:00"));
    }

    @Test
    void bringsBackAnImportantReminder() throws Exception {
        String reminder = "{\"beforeCount\":0,\"beforeUnit\":\"DAY\",\"important\":true}";
        String id = api.addTask(api.reminded("{\"date\":\"2026-12-18\",\"time\":\"09:00\"}", reminder));
        byte[] backup = api.read("/backup").andReturn().getResponse().getContentAsByteArray();
        api.trash(id);

        api.restore(backup).andExpect(status().isNoContent());

        api.read("/tasks").andExpect(jsonPath("$[0].reminder.important").value(true));
    }

    @Test
    void bringsBackTheNightSwitchOfATask() throws Exception {
        String json = "{\"title\":\"Krople do oczu\",\"due\":{\"date\":\"2026-12-18\",\"time\":\"08:00\"},"
                + "\"recurrence\":{\"kind\":\"FIXED\",\"everyCount\":3,\"everyUnit\":\"HOUR\","
                + "\"quietAtNight\":true}}";
        String id = api.addTask(json);
        byte[] backup = api.read("/backup").andReturn().getResponse().getContentAsByteArray();
        api.trash(id);

        api.restore(backup).andExpect(status().isNoContent());

        api.read("/tasks").andExpect(jsonPath("$[0].recurrence.quietAtNight").value(true));
    }

    @Test
    void readsABackupFromBeforeWarranties() throws Exception {
        byte[] backup =
                """
                {"formatVersion":1,"createdAt":"2026-12-17T08:00:00Z","tasks":[],"completions":[],
                 "settings":{"reminderHour":"08:00:00","desktopNotices":true}}"""
                        .getBytes(StandardCharsets.UTF_8);

        api.inspect(backup)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.warranties").value(0))
                .andExpect(jsonPath("$.equipment").value(0))
                .andExpect(jsonPath("$.stickyNotes").value(0))
                .andExpect(jsonPath("$.checklists").value(0))
                .andExpect(jsonPath("$.notePages").value(0));
        api.restore(backup).andExpect(status().isNoContent());
    }

    @Test
    void keepsTheStateBeforeRestoringInTheBackupFolder() throws Exception {
        byte[] backup = api.read("/backup").andReturn().getResponse().getContentAsByteArray();
        api.addTask(api.oneOff("Zapisane przed przywróceniem", null));

        api.restore(backup).andExpect(status().isNoContent());

        assertThat(newestBackupText()).contains("Zapisane przed przywróceniem");
    }

    @Test
    void describesABackupWithoutChangingAnything() throws Exception {
        api.addTask(api.oneOff("Kran", null));
        byte[] backup = api.read("/backup").andReturn().getResponse().getContentAsByteArray();
        api.addTask(api.oneOff("Pudełko", null));

        api.inspect(backup)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tasks").value(1));

        api.read("/tasks").andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void refusesAFileThatIsNotABackupOfTheOrganizer() throws Exception {
        byte[] notABackup = "{\"formatVersion\":1,\"accounts\":[]}".getBytes(StandardCharsets.UTF_8);

        api.restore(notABackup)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("organizer.backup.format"));
        api.inspect("nie json".getBytes(StandardCharsets.UTF_8)).andExpect(status().isUnprocessableContent());
    }

    private byte[] withProofs(byte[] backup, byte[] proof) throws IOException {
        ByteArrayOutputStream changed = new ByteArrayOutputStream();
        try (ZipInputStream source = new ZipInputStream(new ByteArrayInputStream(backup));
                ZipOutputStream target = new ZipOutputStream(changed)) {
            for (ZipEntry entry = source.getNextEntry(); entry != null; entry = source.getNextEntry()) {
                target.putNextEntry(new ZipEntry(entry.getName()));
                target.write(entry.getName().startsWith("proofs/") ? proof : source.readAllBytes());
                target.closeEntry();
            }
        }
        return changed.toByteArray();
    }

    private String newestBackupText() throws IOException {
        try (Stream<Path> files = Files.list(BACKUP_FOLDER)) {
            Path newest = files.filter(file -> file.getFileName().toString().startsWith("organizer-"))
                    .max(Path::compareTo)
                    .orElseThrow();
            return Files.readString(newest);
        }
    }
}
