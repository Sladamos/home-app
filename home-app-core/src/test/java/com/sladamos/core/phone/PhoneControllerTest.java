package com.sladamos.core.phone;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sladamos.HomeApp;
import com.sladamos.core.TestModules;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(classes = HomeApp.class)
@AutoConfigureMockMvc
@Import(TestModules.class)
class PhoneControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void tellsThatPhonesNeedTheCloudDatabase() throws Exception {
        mockMvc.perform(get("/api/core/phones"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false))
                .andExpect(jsonPath("$.phones").isEmpty());
    }

    @Test
    void refusesToShowAPairingCodeWithoutTheCloudDatabase() throws Exception {
        mockMvc.perform(put("/api/core/phone-pairings/" + UUID.randomUUID())).andExpect(status().isConflict());
    }
}
