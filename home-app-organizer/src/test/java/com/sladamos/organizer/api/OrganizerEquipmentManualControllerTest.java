package com.sladamos.organizer.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sladamos.HomeApp;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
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
class OrganizerEquipmentManualControllerTest {

    private static final byte[] PDF = "%PDF-1.7 instrukcja".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] ADDED_PDF = "%PDF-1.4 z pendrive".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] PAGE = "<html>Pomoc</html>".getBytes(StandardCharsets.US_ASCII);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private OrganizerApiClient api;
    private HttpServer producer;

    @BeforeEach
    void startEmptyNextToTheProducersSite() throws IOException {
        jdbcTemplate.update("DELETE FROM organizer.equipment");
        api = new OrganizerApiClient(mockMvc);
        producer = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        producer.createContext("/pralka bosch.pdf", exchange -> answer(exchange, PDF));
        producer.createContext("/pomoc", exchange -> answer(exchange, PAGE));
        producer.start();
    }

    @AfterEach
    void stopTheProducersSite() {
        producer.stop(0);
    }

    private void answer(HttpExchange exchange, byte[] body) throws IOException {
        exchange.sendResponseHeaders(200, body.length);
        exchange.getResponseBody().write(body);
        exchange.close();
    }

    private String address(String path) {
        return "http://127.0.0.1:" + producer.getAddress().getPort() + path;
    }

    private String withLink(String link) throws Exception {
        String id = UUID.randomUUID().toString();
        putLink(id, link);
        return id;
    }

    private void putLink(String id, String link) throws Exception {
        api.putJson("/equipment/" + id, "{\"name\":\"Pralka\",\"manualLink\":\"" + link + "\"}")
                .andExpect(status().is2xxSuccessful());
    }

    @Test
    void downloadsTheManualFromItsLinkToThisComputer() throws Exception {
        String washer = withLink(address("/pralka%20bosch.pdf"));
        String manual = "/equipment/" + washer + "/manual";
        api.read(manual)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.messageKey").value("organizer.manual.notFound"));

        api.download(washer).andExpect(status().isNoContent());

        api.read("/equipment").andExpect(jsonPath("$[0].manual.fileName").value("pralka bosch.pdf"));
        api.read(manual)
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(content().bytes(PDF));
    }

    @Test
    void forgetsTheDownloadedFileWhenTheLinkChanges() throws Exception {
        String washer = withLink(address("/pralka%20bosch.pdf"));
        api.download(washer);

        putLink(washer, address("/pomoc"));

        api.read("/equipment").andExpect(jsonPath("$[0].manual.fileName").doesNotExist());
        api.read("/equipment/" + washer + "/manual").andExpect(status().isNotFound());
    }

    @Test
    void saysWhenTheLinkIsAPageOrDoesNotAnswer() throws Exception {
        String page = withLink(address("/pomoc"));
        String missing = withLink(address("/brak.pdf"));
        String closed = withLink("http://127.0.0.1:1/a.pdf");
        String without = api.addEquipment("Rower");

        api.download(page)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("organizer.manual.notPdf"));
        api.download(missing).andExpect(jsonPath("$.messageKey").value("organizer.manual.unreachable"));
        api.download(closed).andExpect(jsonPath("$.messageKey").value("organizer.manual.unreachable"));
        api.download(without).andExpect(jsonPath("$.messageKey").value("organizer.manual.withoutLink"));
    }

    @Test
    void prefersAFileAddedByHand() throws Exception {
        String washer = withLink(address("/pralka%20bosch.pdf"));
        String manual = "/equipment/" + washer + "/manual";
        api.download(washer);

        api.putFile(manual, "..\\Pralka: instrukcja?.pdf", ADDED_PDF).andExpect(status().isNoContent());

        api.read("/equipment").andExpect(jsonPath("$[0].manual.fileName").value("..\\Pralka: instrukcja?.pdf"));
        api.read(manual).andExpect(content().bytes(ADDED_PDF));
        api.remove(manual).andExpect(status().isNoContent());
        api.remove(manual).andExpect(status().isNoContent());
        api.read("/equipment").andExpect(jsonPath("$[0].manual.fileName").doesNotExist());
    }

    @Test
    void acceptsOnlyAPdfOfKnownEquipment() throws Exception {
        String bike = api.addEquipment("Rower");

        api.putFile("/equipment/" + bike + "/manual", "a.pdf", PAGE)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("organizer.validation.manualKind"));
        api.putFile("/equipment/" + bike + "/manual", " ", PDF)
                .andExpect(jsonPath("$.messageKey").value("organizer.validation.manualName"));
        api.putFile("/equipment/" + UUID.randomUUID() + "/manual", "a.pdf", PDF)
                .andExpect(status().isNotFound());
    }

    @Test
    void removesTheFileWithTheEquipment() throws Exception {
        String bike = api.addEquipment("Rower");
        api.putFile("/equipment/" + bike + "/manual", "a.pdf", PDF);
        Path folder = Path.of("target", "test-manuals", bike);
        assertThat(folder).exists();

        api.trashEquipment(bike);
        assertThat(folder).exists();
        api.remove("/equipment-trash").andExpect(status().isNoContent());

        assertThat(folder).doesNotExist();
    }
}
