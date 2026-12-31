package com.sladamos.trips.domain.cost;

import com.sladamos.trips.domain.person.PersonId;
import java.util.Map;
import java.util.Optional;

/** Who paid how much in grosze, what is still to pay, and who paid the most and by how much more than the next. */
public record Settlement(Map<PersonId, Long> paid, long planned, Optional<PersonId> leader, long lead) {

    public Settlement {
        paid = Map.copyOf(paid);
    }
}
