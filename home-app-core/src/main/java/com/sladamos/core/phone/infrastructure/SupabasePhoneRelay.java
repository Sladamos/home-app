package com.sladamos.core.phone.infrastructure;

import com.sladamos.core.phone.application.Phone;
import com.sladamos.core.phone.application.PhonePairingOpening;
import com.sladamos.core.phone.application.PhonePairingRecord;
import com.sladamos.core.phone.application.PhoneRelay;
import com.sladamos.core.phone.application.RelayAddress;
import com.sladamos.core.phone.application.WaitingPhone;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;

public class SupabasePhoneRelay implements PhoneRelay {

    private final JdbcClient jdbcClient;

    private final RelayAddress relayAddress;

    public SupabasePhoneRelay(JdbcClient jdbcClient, RelayAddress relayAddress) {
        this.jdbcClient = jdbcClient;
        this.relayAddress = relayAddress;
    }

    @Override
    public Optional<RelayAddress> address() {
        return Optional.of(relayAddress);
    }

    @Override
    public void openPairing(PhonePairingOpening phonePairingOpening) {
        jdbcClient
                .sql("INSERT INTO home_app.phone_pairing (id, secret_hash, expires_at)"
                        + " VALUES (:id, :secretHash, :expiresAt)")
                .param("id", phonePairingOpening.pairingId())
                .param("secretHash", phonePairingOpening.secretHash())
                .param("expiresAt", timestampOf(phonePairingOpening.expiresAt()))
                .update();
    }

    @Override
    public Optional<PhonePairingRecord> pairing(UUID pairingId) {
        return jdbcClient
                .sql("SELECT expires_at, phone_name, number FROM home_app.phone_pairing WHERE id = :id")
                .param("id", pairingId)
                .query((row, position) -> pairingOf(row))
                .optional();
    }

    @Override
    public boolean connectWaitingPhone(UUID pairingId, Instant now) {
        int connected = jdbcClient
                .sql(
                        """
                        WITH confirmed AS (
                            DELETE FROM home_app.phone_pairing
                            WHERE id = :id AND phone_id IS NOT NULL AND expires_at > :now
                            RETURNING phone_id, phone_name, phone_key_hash
                        )
                        INSERT INTO home_app.phone (id, name, key_hash, last_seen_at, connected_at)
                        SELECT phone_id, phone_name, phone_key_hash, :now, :now FROM confirmed
                        """)
                .param("id", pairingId)
                .param("now", timestampOf(now))
                .update();
        return connected == 1;
    }

    @Override
    public void closePairing(UUID pairingId) {
        jdbcClient
                .sql("DELETE FROM home_app.phone_pairing WHERE id = :id")
                .param("id", pairingId)
                .update();
    }

    @Override
    public void closeExpiredPairings(Instant now) {
        jdbcClient
                .sql("DELETE FROM home_app.phone_pairing WHERE expires_at <= :now")
                .param("now", timestampOf(now))
                .update();
    }

    @Override
    public List<Phone> phones() {
        return jdbcClient
                .sql("SELECT id, name, last_seen_at, connected_at FROM home_app.phone ORDER BY last_seen_at DESC, id")
                .query((row, position) -> phoneOf(row))
                .list();
    }

    @Override
    public void disconnect(UUID phoneId) {
        jdbcClient
                .sql("DELETE FROM home_app.phone WHERE id = :id")
                .param("id", phoneId)
                .update();
    }

    @Override
    public void disconnectConnectedBefore(Instant connectedAt) {
        jdbcClient
                .sql("DELETE FROM home_app.phone WHERE connected_at <= :connectedAt")
                .param("connectedAt", timestampOf(connectedAt))
                .update();
    }

    private PhonePairingRecord pairingOf(ResultSet row) throws SQLException {
        Instant expiresAt = instantOf(row, "expires_at");
        String number = row.getString("number");
        String phoneName = row.getString("phone_name");
        Optional<WaitingPhone> waitingPhone =
                Optional.ofNullable(phoneName).map(name -> new WaitingPhone(name, number));
        return new PhonePairingRecord(expiresAt, waitingPhone);
    }

    private Phone phoneOf(ResultSet row) throws SQLException {
        UUID id = row.getObject("id", UUID.class);
        Instant lastSeenAt = instantOf(row, "last_seen_at");
        Instant connectedAt = instantOf(row, "connected_at");
        return new Phone(id, row.getString("name"), lastSeenAt, connectedAt);
    }

    private Instant instantOf(ResultSet row, String column) throws SQLException {
        return row.getObject(column, OffsetDateTime.class).toInstant();
    }

    private OffsetDateTime timestampOf(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }
}
