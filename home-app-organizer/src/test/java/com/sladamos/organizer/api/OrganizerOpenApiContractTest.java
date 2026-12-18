package com.sladamos.organizer.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sladamos.HomeApp;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(classes = HomeApp.class)
@AutoConfigureMockMvc
class OrganizerOpenApiContractTest {

    private static final Path CONTRACT = Path.of("openapi", "organizer-api.json");

    private static final String UPDATE_FLAG = "openapi.update";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void publishesTheCommittedApiContract() throws Exception {
        String published = mockMvc.perform(get("/v3/api-docs/organizer"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        JsonNode publishedContract = objectMapper.readTree(published);
        if (Boolean.getBoolean(UPDATE_FLAG)) {
            String prettyContract =
                    objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(publishedContract);
            Files.createDirectories(CONTRACT.getParent());
            Files.writeString(CONTRACT, prettyContract + "\n");
        }

        String committed = Files.readString(CONTRACT);
        JsonNode committedContract = objectMapper.readTree(committed);
        assertThat(publishedContract)
                .as("The API changed. Review the change and refresh %s with -D%s=true", CONTRACT, UPDATE_FLAG)
                .isEqualTo(committedContract);
    }
}
