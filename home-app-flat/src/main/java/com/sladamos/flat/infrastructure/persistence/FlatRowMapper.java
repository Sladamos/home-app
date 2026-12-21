package com.sladamos.flat.infrastructure.persistence;

import com.sladamos.flat.domain.flat.Flat;
import com.sladamos.flat.domain.flat.FlatAmenity;
import com.sladamos.flat.domain.flat.FlatContact;
import com.sladamos.flat.domain.flat.FlatCosts;
import com.sladamos.flat.domain.flat.FlatDetails;
import com.sladamos.flat.domain.flat.FlatFacts;
import com.sladamos.flat.domain.flat.FlatFeatures;
import com.sladamos.flat.domain.flat.FlatId;
import com.sladamos.flat.domain.flat.FlatImpressions;
import com.sladamos.flat.domain.flat.FlatLink;
import com.sladamos.flat.domain.flat.FlatName;
import com.sladamos.flat.domain.flat.FlatNotes;
import com.sladamos.flat.domain.flat.FlatState;
import com.sladamos.flat.domain.flat.FlatStatus;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;

@Component
public class FlatRowMapper implements RowMapper<Flat> {

    private static final String SEPARATOR = ",";

    @Override
    public Flat mapRow(ResultSet row, int position) throws SQLException {
        FlatId id = new FlatId(row.getObject("id", UUID.class));
        FlatDetails details = new FlatDetails(
                new FlatName(row.getString("name")),
                new FlatLink(row.getString("link")),
                new FlatContact(row.getString("contact")),
                new FlatNotes(row.getString("notes")));
        FlatCosts costs = new FlatCosts(
                row.getInt("rent"),
                row.getInt("administration"),
                row.getInt("utilities"),
                row.getInt("deposit"),
                row.getInt("commission"));
        FlatFacts facts = new FlatFacts(
                Optional.ofNullable(row.getBigDecimal("size")),
                Optional.ofNullable(row.getObject("rooms", Integer.class)),
                Optional.ofNullable(row.getObject("floor", Integer.class)),
                Optional.ofNullable(row.getObject("commute_minutes", Integer.class)));
        FlatImpressions impressions =
                new FlatImpressions(row.getInt("bright"), row.getInt("quiet"), row.getInt("kitchen"));
        FlatFeatures features = new FlatFeatures(facts, amenitiesOf(row.getString("amenities")), impressions);
        FlatState state = new FlatState(
                FlatStatus.valueOf(row.getString("status")),
                Optional.ofNullable(row.getObject("visit_at", LocalDateTime.class)),
                Optional.ofNullable(row.getObject("trashed_on", LocalDate.class)));
        return new Flat(id, details, costs, features, state);
    }

    public Map<String, Object> parametersOf(Flat flat) {
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("id", flat.id().value());
        FlatDetails details = flat.details();
        parameters.put("name", details.name().value());
        parameters.put("link", details.link().value());
        parameters.put("contact", details.contact().value());
        parameters.put("notes", details.notes().value());
        FlatCosts costs = flat.costs();
        parameters.put("rent", costs.rent());
        parameters.put("administration", costs.administration());
        parameters.put("utilities", costs.utilities());
        parameters.put("deposit", costs.deposit());
        parameters.put("commission", costs.commission());
        FlatFacts facts = flat.features().facts();
        parameters.put("size", facts.size().orElse(null));
        parameters.put("rooms", facts.rooms().orElse(null));
        parameters.put("floor", facts.floor().orElse(null));
        parameters.put("commute_minutes", facts.commuteMinutes().orElse(null));
        parameters.put("amenities", textOf(flat.features().amenities()));
        FlatImpressions impressions = flat.features().impressions();
        parameters.put("bright", impressions.bright());
        parameters.put("quiet", impressions.quiet());
        parameters.put("kitchen", impressions.kitchen());
        FlatState state = flat.state();
        parameters.put("status", state.status().name());
        parameters.put("visit_at", state.visitAt().orElse(null));
        parameters.put("trashed_on", state.trashedOn().orElse(null));
        return parameters;
    }

    private Set<FlatAmenity> amenitiesOf(String text) {
        return Stream.of(text.split(SEPARATOR))
                .filter(name -> !name.isEmpty())
                .map(FlatAmenity::valueOf)
                .collect(Collectors.toSet());
    }

    private String textOf(Set<FlatAmenity> amenities) {
        return amenities.stream().sorted().map(FlatAmenity::name).collect(Collectors.joining(SEPARATOR));
    }
}
