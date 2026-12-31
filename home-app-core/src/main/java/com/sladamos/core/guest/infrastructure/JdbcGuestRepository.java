package com.sladamos.core.guest.infrastructure;

import com.sladamos.core.guest.application.Guest;
import com.sladamos.core.guest.application.GuestName;
import com.sladamos.core.guest.application.GuestRepository;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

public class JdbcGuestRepository implements GuestRepository {

    private final JdbcClient jdbcClient;
    private final TransactionTemplate transactionTemplate;

    public JdbcGuestRepository(JdbcClient jdbcClient, TransactionTemplate transactionTemplate) {
        this.jdbcClient = jdbcClient;
        this.transactionTemplate = transactionTemplate;
    }

    @Override
    public List<Guest> all() {
        Map<UUID, Set<String>> modules = sharedModules();
        return jdbcClient
                .sql("SELECT id, name, login, blocked FROM home_app.guest ORDER BY created_at, id")
                .query((row, number) -> {
                    UUID id = row.getObject("id", UUID.class);
                    return new Guest(
                            id,
                            new GuestName(row.getString("name")),
                            row.getString("login"),
                            row.getBoolean("blocked"),
                            modules.getOrDefault(id, Set.of()));
                })
                .list();
    }

    @Override
    public Optional<Guest> find(UUID guestId) {
        return all().stream().filter(guest -> guest.id().equals(guestId)).findFirst();
    }

    @Override
    public void save(Guest guest) {
        transactionTemplate.executeWithoutResult(status -> {
            int changed = jdbcClient
                    .sql("UPDATE home_app.guest SET name = :name, blocked = :blocked WHERE id = :id")
                    .param("name", guest.name().value())
                    .param("blocked", guest.blocked())
                    .param("id", guest.id())
                    .update();
            if (changed == 0) {
                jdbcClient
                        .sql("INSERT INTO home_app.guest (id, name, login, blocked, created_at)"
                                + " VALUES (:id, :name, :login, :blocked, now())")
                        .param("id", guest.id())
                        .param("name", guest.name().value())
                        .param("login", guest.login())
                        .param("blocked", guest.blocked())
                        .update();
            }
            jdbcClient
                    .sql("DELETE FROM home_app.guest_module WHERE guest_id = :id")
                    .param("id", guest.id())
                    .update();
            guest.modules().forEach(moduleId -> jdbcClient
                    .sql("INSERT INTO home_app.guest_module (guest_id, module_id) VALUES (:id, :module)")
                    .param("id", guest.id())
                    .param("module", moduleId)
                    .update());
        });
    }

    @Override
    public void remove(UUID guestId) {
        jdbcClient
                .sql("DELETE FROM home_app.guest WHERE id = :id")
                .param("id", guestId)
                .update();
    }

    @Override
    public Optional<GuestName> hostName() {
        return jdbcClient
                .sql("SELECT name FROM home_app.guest_host WHERE id = 1")
                .query(String.class)
                .optional()
                .map(GuestName::new);
    }

    @Override
    public void nameHost(GuestName name) {
        int changed = jdbcClient
                .sql("UPDATE home_app.guest_host SET name = :name WHERE id = 1")
                .param("name", name.value())
                .update();
        if (changed == 0) {
            jdbcClient
                    .sql("INSERT INTO home_app.guest_host (id, name) VALUES (1, :name)")
                    .param("name", name.value())
                    .update();
        }
    }

    private Map<UUID, Set<String>> sharedModules() {
        return jdbcClient
                .sql("SELECT guest_id, module_id FROM home_app.guest_module")
                .query((row, number) -> Map.entry(row.getObject("guest_id", UUID.class), row.getString("module_id")))
                .list()
                .stream()
                .collect(Collectors.groupingBy(
                        Map.Entry::getKey,
                        Collectors.mapping(Map.Entry::getValue, Collectors.toCollection(HashSet::new))));
    }
}
