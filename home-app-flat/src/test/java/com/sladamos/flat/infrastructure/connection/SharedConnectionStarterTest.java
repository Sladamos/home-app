package com.sladamos.flat.infrastructure.connection;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.flat.application.sharing.SharedConnectionState;
import com.sladamos.flat.application.sharing.SharedDatabaseAddress;
import com.sladamos.flat.infrastructure.migration.FlatMigrations;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import tools.jackson.databind.json.JsonMapper;

class SharedConnectionStarterTest {

    private static final String URL_OPTIONS = ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE";

    @TempDir
    private Path folder;

    private final String database = "started-" + UUID.randomUUID();

    private final DriverManagerDataSource ownDataSource =
            new DriverManagerDataSource("jdbc:h2:mem:own-" + UUID.randomUUID() + URL_OPTIONS, "own", "own");

    private FlatDatabase flatDatabase() {
        String template = "jdbc:h2:mem:{database}" + URL_OPTIONS + ";IFEXISTS=TRUE";
        return new FlatDatabase(ownDataSource, new SharedDataSourceFactory(template));
    }

    private SharedAddressFile sharedAddressFile() {
        return new SharedAddressFile(folder, JsonMapper.builder().build());
    }

    private SharedDatabaseAddress address() {
        return new SharedDatabaseAddress("localhost", 5432, database, "her", "secret");
    }

    @Test
    void returnsToTheSharedFlatsAfterARestart() {
        DriverManagerDataSource herDataSource =
                new DriverManagerDataSource("jdbc:h2:mem:" + database + URL_OPTIONS, "her", "secret");
        new FlatMigrations(herDataSource).afterPropertiesSet();
        sharedAddressFile().save(address());
        FlatDatabase flatDatabase = flatDatabase();

        new SharedConnectionStarter(flatDatabase, sharedAddressFile()).afterPropertiesSet();

        assertThat(flatDatabase.state()).isEqualTo(SharedConnectionState.CONNECTED);
        Integer version = new JdbcTemplate(flatDatabase.dataSource())
                .queryForObject("SELECT version FROM flat.database_version", Integer.class);
        assertThat(version).isEqualTo(1);
    }

    @Test
    void startsAlsoWhenTheOtherDatabaseDoesNotAnswer() {
        sharedAddressFile().save(address());
        FlatDatabase flatDatabase = flatDatabase();

        new SharedConnectionStarter(flatDatabase, sharedAddressFile()).afterPropertiesSet();

        assertThat(flatDatabase.state()).isEqualTo(SharedConnectionState.UNREACHABLE);
    }

    @Test
    void ignoresAFileItCannotRead() throws IOException {
        Files.writeString(folder.resolve("connection.json"), "{broken");
        FlatDatabase flatDatabase = flatDatabase();

        new SharedConnectionStarter(flatDatabase, sharedAddressFile()).afterPropertiesSet();

        assertThat(flatDatabase.state()).isEqualTo(SharedConnectionState.OWN);
    }
}
