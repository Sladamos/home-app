package com.sladamos.core.guest.infrastructure;

import com.sladamos.core.HostDatabase;
import com.sladamos.core.SharedHost;
import com.sladamos.core.guest.application.GuestAddress;
import com.sladamos.core.guest.application.GuestCode;
import com.sladamos.core.guest.application.HostLink;
import com.sladamos.core.guest.application.HostState;
import com.zaxxer.hikari.HikariDataSource;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** The database of another person, which this computer visits as a guest. */
public class GuestHostLink implements HostLink, HostDatabase, DisposableBean {

    private static final Logger log = LoggerFactory.getLogger(GuestHostLink.class);

    private static final int MOST_CONNECTIONS = 2;

    private static final int CONNECTION_TIMEOUT_MILLIS = 10_000;

    private static final int IDLE_TIMEOUT_MILLIS = 60_000;

    private final String urlTemplate;
    private final AtomicReference<Optional<SharedHost>> visited = new AtomicReference<>(Optional.empty());
    private final AtomicReference<Optional<HikariDataSource>> pool = new AtomicReference<>(Optional.empty());

    public GuestHostLink(String urlTemplate) {
        this.urlTemplate = urlTemplate;
    }

    @Override
    public Optional<SharedHost> current() {
        return visited.get();
    }

    @Override
    public boolean answers(GuestAddress address) {
        DataSource single = new DriverManagerDataSource(urlOf(address), address.user(), address.password());
        return answers(single);
    }

    @Override
    public void use(GuestCode code) {
        HikariDataSource next = poolOf(code.address());
        Optional<HikariDataSource> previous = pool.getAndSet(Optional.of(next));
        visited.set(Optional.of(new SharedHost(code.hostName(), next)));
        previous.ifPresent(HikariDataSource::close);
    }

    @Override
    public void drop() {
        visited.set(Optional.empty());
        Optional<HikariDataSource> previous = pool.getAndSet(Optional.empty());
        previous.ifPresent(HikariDataSource::close);
    }

    @Override
    public HostState state() {
        Optional<SharedHost> host = visited.get();
        if (host.isEmpty()) {
            return HostState.NONE;
        }
        return answers(host.get().dataSource()) ? HostState.CONNECTED : HostState.UNREACHABLE;
    }

    @Override
    public void destroy() {
        drop();
    }

    private boolean answers(DataSource dataSource) {
        try {
            new JdbcTemplate(dataSource).queryForObject("SELECT 1", Integer.class);
            return true;
        } catch (DataAccessException exception) {
            log.warn("The visited database does not answer: {}", exception.getMessage());
            return false;
        }
    }

    private HikariDataSource poolOf(GuestAddress address) {
        HikariDataSource next = new HikariDataSource();
        next.setPoolName("visited-host");
        next.setJdbcUrl(urlOf(address));
        next.setUsername(address.user());
        next.setPassword(address.password());
        next.setMaximumPoolSize(MOST_CONNECTIONS);
        next.setMinimumIdle(0);
        next.setIdleTimeout(IDLE_TIMEOUT_MILLIS);
        next.setConnectionTimeout(CONNECTION_TIMEOUT_MILLIS);
        next.setInitializationFailTimeout(-1);
        return next;
    }

    private String urlOf(GuestAddress address) {
        return urlTemplate
                .replace("{host}", address.host())
                .replace("{port}", String.valueOf(address.port()))
                .replace("{database}", address.database());
    }
}
