package com.sladamos.launcher.setup;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ConnectionStringReaderTest {

    private static final String SUPABASE =
            "postgresql://postgres.abcdefgh:[YOUR-PASSWORD]@aws-0-eu-central-1.pooler.supabase.com:5432/postgres";

    private final ConnectionStringReader connectionStringReader = new ConnectionStringReader();

    @Test
    void turnsTheSupabaseConnectionStringIntoDatabaseSettings() {
        assertThat(connectionStringReader.read(SUPABASE, "tajne:hasło@1"))
                .contains(new DatabaseSettings(
                        "jdbc:postgresql://aws-0-eu-central-1.pooler.supabase.com:5432/postgres?sslmode=require",
                        "postgres.abcdefgh",
                        "tajne:hasło@1"));
    }

    @Test
    void takesThePasswordWrittenInTheAddressWhenTheFieldIsEmpty() {
        String withPassword = "postgres://reader:p@ss:word@db.example.org:6543/library?sslmode=verify-full";

        assertThat(connectionStringReader.read(withPassword, ""))
                .contains(new DatabaseSettings(
                        "jdbc:postgresql://db.example.org:6543/library?sslmode=verify-full", "reader", "p@ss:word"));
    }

    @Test
    void keepsOtherParametersAndAddsEncryption() {
        String withParameters = "postgresql://reader@db.example.org:5432/library?application_name=homeapp";

        assertThat(connectionStringReader.read(withParameters, "secret"))
                .map(DatabaseSettings::url)
                .contains("jdbc:postgresql://db.example.org:5432/library?application_name=homeapp&sslmode=require");
    }

    @Test
    void refusesAnAddressWithoutAUserOrAPassword() {
        assertThat(connectionStringReader.read(SUPABASE, "")).isEmpty();
        assertThat(connectionStringReader.read("postgresql://db.example.org:5432/library", "secret"))
                .isEmpty();
        assertThat(connectionStringReader.read("jdbc:postgresql://db.example.org:5432/library", "secret"))
                .isEmpty();
        assertThat(connectionStringReader.read("", "secret")).isEmpty();
    }
}
