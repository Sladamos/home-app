package com.sladamos.launcher.setup;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ConnectionStringReaderTest {

    private static final String SUPABASE =
            "postgresql://postgres.abcdefgh:[YOUR-PASSWORD]@aws-0-eu-central-1.pooler.supabase.com:6543/postgres";

    private final ConnectionStringReader connectionStringReader = new ConnectionStringReader();

    @Test
    void turnsTheSupabaseConnectionStringIntoDatabaseSettings() {
        assertThat(connectionStringReader.read(SUPABASE, "tajne:hasło@1"))
                .contains(new DatabaseSettings(
                        "jdbc:postgresql://aws-0-eu-central-1.pooler.supabase.com:6543/postgres?sslmode=require&prepareThreshold=0",
                        "postgres.abcdefgh",
                        "tajne:hasło@1"));
    }

    @Test
    void takesThePasswordWrittenInTheAddressWhenTheFieldIsEmpty() {
        String withPassword = "postgres://reader:p@ss:word@db.example.org:6543/library?sslmode=verify-full";

        assertThat(connectionStringReader.read(withPassword, ""))
                .contains(new DatabaseSettings(
                        "jdbc:postgresql://db.example.org:6543/library?sslmode=verify-full&prepareThreshold=0",
                        "reader",
                        "p@ss:word"));
    }

    @Test
    void keepsOtherParametersAndAddsEncryptionAndNoServerPreparedStatements() {
        String withParameters = "postgresql://reader@db.example.org:5432/library?application_name=homeapp";

        assertThat(connectionStringReader.read(withParameters, "secret"))
                .map(DatabaseSettings::url)
                .contains("jdbc:postgresql://db.example.org:5432/library?application_name=homeapp&sslmode=require"
                        + "&prepareThreshold=0");
    }

    @Test
    void keepsThePreparedStatementThresholdChosenByTheUser() {
        String withThreshold = "postgresql://reader@db.example.org:6543/library?prepareThreshold=5";

        assertThat(connectionStringReader.read(withThreshold, "secret"))
                .map(DatabaseSettings::url)
                .contains("jdbc:postgresql://db.example.org:6543/library?prepareThreshold=5&sslmode=require");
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
