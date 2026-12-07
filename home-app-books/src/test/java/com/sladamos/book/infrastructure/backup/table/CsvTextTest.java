package com.sladamos.book.infrastructure.backup.table;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

class CsvTextTest {

    private final CsvText csvText = new CsvText();

    @Test
    void shouldQuoteACellWithACommaSoNoProgramSplitsIt() {
        String text = csvText.textOf(List.of(List.of("Aftermath", "Stare konflikty, nowi bohaterowie")));

        assertThat(text).isEqualTo("﻿Aftermath;\"Stare konflikty, nowi bohaterowie\"\r\n");
    }

    @Test
    void shouldQuoteACellWithATab() {
        String text = csvText.textOf(List.of(List.of("jeden\tdwa")));

        assertThat(text).isEqualTo("﻿\"jeden\tdwa\"\r\n");
    }

    @Test
    void shouldLeaveAPlainCellAsItIs() {
        String text = csvText.textOf(List.of(List.of("Lalka", "", "Bolesław Prus")));

        assertThat(text).isEqualTo("﻿Lalka;;Bolesław Prus\r\n");
    }

    @Test
    void shouldReadBackEveryCellItWrote() {
        List<List<String>> rows = List.of(
                List.of("Tytuł", "Opis"),
                List.of("Aftermath", "Stare konflikty, nowi bohaterowie; \"Rae Sloane\"\nDrugi akapit."),
                List.of("Lalka", ""));

        List<List<String>> readBack =
                csvText.rowsOf(csvText.decoded(csvText.textOf(rows).getBytes(StandardCharsets.UTF_8)));

        assertThat(readBack).isEqualTo(rows);
    }

    @Test
    void shouldKeepTheSemicolonsAsSeparatorsWhenADescriptionHasManyCommas() {
        String commas = "jeden, dwa, trzy, cztery, pięć, sześć, siedem, osiem, dziewięć, dziesięć";
        List<List<String>> rows =
                List.of(List.of("Tytuł", "Autor", "Opis"), List.of("Pan Tadeusz", "Mickiewicz", commas));

        List<List<String>> readBack =
                csvText.rowsOf(csvText.decoded(csvText.textOf(rows).getBytes(StandardCharsets.UTF_8)));

        assertThat(readBack).isEqualTo(rows);
    }
}
