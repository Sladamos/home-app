package com.sladamos.trips.domain.cost;

import com.sladamos.trips.domain.person.PersonId;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public record TripCosts(List<Cost> costs) {

    public TripCosts {
        costs = List.copyOf(costs);
    }

    public Settlement settle(List<PersonId> people) {
        Map<PersonId, Long> paid = new LinkedHashMap<>();
        people.forEach(person -> paid.put(person, 0L));
        long planned = 0;
        for (Cost cost : costs) {
            Optional<PersonId> payer = cost.details().paidBy();
            if (payer.isEmpty()) {
                planned += cost.grosze();
            } else {
                paid.merge(payer.get(), cost.grosze(), Long::sum);
            }
        }
        List<Map.Entry<PersonId, Long>> order = paid.entrySet().stream()
                .sorted(Map.Entry.<PersonId, Long>comparingByValue(Comparator.reverseOrder()))
                .toList();
        long first = order.isEmpty() ? 0 : order.get(0).getValue();
        long second = order.size() < 2 ? 0 : order.get(1).getValue();
        Optional<PersonId> leader = first > second ? Optional.of(order.get(0).getKey()) : Optional.empty();
        return new Settlement(paid, planned, leader, first - second);
    }
}
