package com.sladamos.finance.api;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sladamos.HomeApp;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(classes = HomeApp.class)
@AutoConfigureMockMvc
@Transactional
class FinanceKindControllerTest {

    private static final String PETS = "{\"name\":\"Zwierzęta\",\"icon\":\"star\",\"purpose\":\"MUST\"}";

    private static final String[] STARTING_KINDS = {
        "Jedzenie",
        "Opłaty",
        "Zakupy",
        "Dla mnie",
        "Ubiór",
        "Usługi",
        "Prezenty",
        "Wycieczki",
        "Rozrywka",
        "Dom",
        "Zdrowie",
        "Transport"
    };

    @Autowired
    private MockMvc mockMvc;

    private FinanceApiClient finance;

    @BeforeEach
    void createClient() {
        finance = new FinanceApiClient(mockMvc);
    }

    private String addPets() throws Exception {
        String id = UUID.randomUUID().toString();
        finance.putJson("/kinds/" + id, PETS).andExpect(status().isCreated());
        return id;
    }

    @Test
    void startsWithTheKindsFromTheSpecification() throws Exception {
        finance.read("/kinds")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", contains(STARTING_KINDS)))
                .andExpect(jsonPath("$[?(@.name == 'Dla mnie')].purpose", contains("WANT")));
    }

    @Test
    void addsChangesAndArchivesAKind() throws Exception {
        String path = "/kinds/" + addPets();

        finance.putJson(path, PETS).andExpect(status().isOk());
        finance.patchJson(path, "{\"purpose\":\"WANT\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Zwierzęta"))
                .andExpect(jsonPath("$.purpose").value("WANT"));
        finance.patchJson(path, "{\"archived\":true}")
                .andExpect(jsonPath("$.archived").value(true));
        finance.read("/kinds").andExpect(jsonPath("$[12].name").value("Zwierzęta"));
    }

    @Test
    void removesOnlyAnUnusedKind() throws Exception {
        String unused = addPets();
        String food = finance.kindNamed("Jedzenie");
        finance.addOperation(finance.expense(FinanceApiClient.FIRST_ACCOUNT, finance.part(food, 2000)));

        finance.remove("/kinds/" + unused).andExpect(status().isNoContent());
        finance.remove("/kinds/" + unused).andExpect(status().isNoContent());
        finance.remove("/kinds/" + food)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.kind.used"));
        finance.read("/kinds").andExpect(jsonPath("$[*].id", not(hasItem(unused))));
    }

    @Test
    void remembersWhichKindsTheStartPageShows() throws Exception {
        String food = finance.kindNamed("Jedzenie");
        String pets = addPets();
        String exceptBoth = "{\"mode\":\"EXCEPT\",\"kindIds\":[\"" + food + "\",\"" + pets + "\"]}";

        finance.read("/highlighted-kinds")
                .andExpect(jsonPath("$.mode").value("BIGGEST"))
                .andExpect(jsonPath("$.kindIds", empty()));
        finance.putJson("/highlighted-kinds", exceptBoth).andExpect(status().isNoContent());
        finance.putJson("/highlighted-kinds", exceptBoth).andExpect(status().isNoContent());
        finance.read("/highlighted-kinds")
                .andExpect(jsonPath("$.mode").value("EXCEPT"))
                .andExpect(jsonPath("$.kindIds", containsInAnyOrder(food, pets)));
        finance.remove("/kinds/" + pets).andExpect(status().isNoContent());
        finance.read("/highlighted-kinds").andExpect(jsonPath("$.kindIds", contains(food)));
        finance.putJson("/highlighted-kinds", "{\"mode\":\"BIGGEST\"}").andExpect(status().isNoContent());
        finance.read("/highlighted-kinds").andExpect(jsonPath("$.kindIds", empty()));
    }

    @Test
    void explainsWrongRequests() throws Exception {
        String missing = "/kinds/" + UUID.randomUUID();
        String chosenUnknown = "{\"mode\":\"CHOSEN\",\"kindIds\":[\"" + UUID.randomUUID() + "\"]}";

        finance.putJson(missing, PETS.replace("Zwierzęta", "jedzenie"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.kind.nameTaken"));
        finance.putJson(missing, "{\"name\":\"X\",\"icon\":\"star\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.messageKey").value("finance.validation.purpose"));
        finance.patchJson(missing, "{}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.messageKey").value("finance.kind.notFound"));
        finance.putJson("/highlighted-kinds", "{\"mode\":\"CHOSEN\",\"kindIds\":[]}")
                .andExpect(status().isBadRequest());
        finance.putJson("/highlighted-kinds", chosenUnknown)
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.messageKey").value("finance.operation.unknownKind"));
    }
}
