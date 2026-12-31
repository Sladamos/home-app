package com.sladamos.trips.infrastructure.persistence;

import com.sladamos.trips.domain.Change;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

/** The columns every changed row gets: who changed it and when. */
@Component
public class ChangeParameters {

    public Map<String, Object> of(Change<?> change) {
        Map<String, Object> parameters = new LinkedHashMap<>();
        parameters.put("changedBy", change.by().value());
        parameters.put("changedAt", OffsetDateTime.ofInstant(change.at(), ZoneOffset.UTC));
        return parameters;
    }
}
