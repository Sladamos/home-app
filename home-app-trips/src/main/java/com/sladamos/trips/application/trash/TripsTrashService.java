package com.sladamos.trips.application.trash;

import com.sladamos.trips.application.TripsChanges;
import com.sladamos.trips.application.TripsSeat;
import com.sladamos.trips.application.TripsTransactional;
import com.sladamos.trips.domain.Change;
import com.sladamos.trips.domain.exception.TripsNotFoundException;
import com.sladamos.trips.domain.exception.TripsRuleViolationException;
import com.sladamos.trips.domain.trash.TrashItem;
import com.sladamos.trips.domain.trash.TrashRepository;
import com.sladamos.trips.domain.trash.TrashedEntry;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
@TripsTransactional
public class TripsTrashService {

    private static final int KEPT_DAYS = 30;

    private final TrashRepository trashRepository;
    private final TripsChanges tripsChanges;

    public TripsTrashService(TrashRepository trashRepository, TripsChanges tripsChanges) {
        this.trashRepository = trashRepository;
        this.tripsChanges = tripsChanges;
    }

    @TripsTransactional(readOnly = true)
    public List<TrashedView> all() {
        List<TrashedEntry> entries = trashRepository.all();
        return entries.stream()
                .map(entry -> new TrashedView(
                        entry.item().kind(),
                        entry.item().id(),
                        entry.name(),
                        entry.trip().id(),
                        entry.trip().place(),
                        entry.trashedOn()))
                .sorted(Comparator.comparing(TrashedView::trashedOn).reversed())
                .toList();
    }

    public void moveToTrash(TrashItem item) {
        Change<TrashItem> change = tripsChanges.of(item);
        trashRepository.moveToTrash(change);
    }

    public void restore(TrashItem item) {
        Change<TrashItem> change = tripsChanges.of(item);
        if (!trashRepository.restore(change)) {
            throw new TripsNotFoundException("trips.notFound");
        }
    }

    public void empty() {
        requireOwner();
        LocalDate today = tripsChanges.today();
        trashRepository.removeTrashedOnOrBefore(today);
    }

    public void purgeExpired() {
        TripsSeat seat = tripsChanges.seat();
        if (seat.isGuest()) {
            return;
        }
        LocalDate today = tripsChanges.today();
        trashRepository.removeTrashedOnOrBefore(today.minusDays(KEPT_DAYS));
    }

    private void requireOwner() {
        TripsSeat seat = tripsChanges.seat();
        if (seat.isGuest()) {
            throw new TripsRuleViolationException("trips.trash.ownerOnly");
        }
    }
}
