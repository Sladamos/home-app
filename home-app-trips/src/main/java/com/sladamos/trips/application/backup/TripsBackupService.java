package com.sladamos.trips.application.backup;

import com.sladamos.trips.application.TripsConnection;
import com.sladamos.trips.application.TripsSeat;
import com.sladamos.trips.application.TripsTransactional;
import com.sladamos.trips.domain.exception.TripsRuleViolationException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service
@TripsTransactional
public class TripsBackupService {

    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private final TripsContentsRepository tripsContentsRepository;
    private final TripsBackupFormat tripsBackupFormat;
    private final TripsBackupStore tripsBackupStore;
    private final TripsConnection tripsConnection;
    private final Clock clock;

    public TripsBackupService(
            TripsContentsRepository tripsContentsRepository,
            TripsBackupFormat tripsBackupFormat,
            TripsBackupStore tripsBackupStore,
            TripsConnection tripsConnection,
            @Qualifier("tripsClock") Clock clock) {
        this.tripsContentsRepository = tripsContentsRepository;
        this.tripsBackupFormat = tripsBackupFormat;
        this.tripsBackupStore = tripsBackupStore;
        this.tripsConnection = tripsConnection;
        this.clock = clock;
    }

    @TripsTransactional(readOnly = true)
    public TripsBackupFile create() {
        Instant now = clock.instant();
        TripsContents contents = tripsContentsRepository.current();
        byte[] content = tripsBackupFormat.write(new TripsBackup(now, contents));
        LocalDateTime localTime = LocalDateTime.ofInstant(now, clock.getZone());
        return new TripsBackupFile("trips-" + FILE_TIME.format(localTime) + ".zip", content);
    }

    /** A guest's computer keeps no copy: the trips live in the visited database, whose owner keeps them. */
    @TripsTransactional(readOnly = true)
    public void keepDaily() {
        TripsSeat seat = tripsConnection.seat();
        if (seat.isGuest()) {
            return;
        }
        TripsBackupFile file = create();
        tripsBackupStore.keep(file);
    }

    public TripsBackupSummaryView summaryOf(byte[] file) {
        TripsBackup backup = tripsBackupFormat.read(file);
        int trips = backup.contents().rowsOf("trip").size();
        return new TripsBackupSummaryView(backup.createdAt(), trips);
    }

    public void restore(byte[] file) {
        TripsSeat seat = tripsConnection.seat();
        if (seat.isGuest()) {
            throw new TripsRuleViolationException("trips.backup.shared");
        }
        TripsBackup backup = tripsBackupFormat.read(file);
        TripsBackupFile previous = create();
        tripsBackupStore.keep(previous);
        tripsContentsRepository.replace(backup.contents());
    }
}
