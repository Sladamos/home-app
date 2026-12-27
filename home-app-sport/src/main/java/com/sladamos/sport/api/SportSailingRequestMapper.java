package com.sladamos.sport.api;

import com.sladamos.sport.api.request.CruiseBoardRequest;
import com.sladamos.sport.api.request.PatchCruiseRequest;
import com.sladamos.sport.api.request.PutCruiseRequest;
import com.sladamos.sport.api.request.PutLogbookEntryRequest;
import com.sladamos.sport.api.request.SailingHoursRequest;
import com.sladamos.sport.api.request.WaypointRequest;
import com.sladamos.sport.application.sailing.ChangeCruiseCommand;
import com.sladamos.sport.application.sailing.PutCruiseCommand;
import com.sladamos.sport.domain.exception.InvalidSportValueException;
import com.sladamos.sport.domain.sailing.CruiseBoard;
import com.sladamos.sport.domain.sailing.CruiseChanges;
import com.sladamos.sport.domain.sailing.CruiseDetails;
import com.sladamos.sport.domain.sailing.CruiseId;
import com.sladamos.sport.domain.sailing.CruisePeriod;
import com.sladamos.sport.domain.sailing.LogbookEntry;
import com.sladamos.sport.domain.sailing.LogbookEntryId;
import com.sladamos.sport.domain.sailing.LogbookNote;
import com.sladamos.sport.domain.sailing.SailingHours;
import com.sladamos.sport.domain.sailing.Waypoint;
import com.sladamos.sport.domain.sailing.Wind;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class SportSailingRequestMapper {

    public PutCruiseCommand putCruiseCommand(CruiseId id, PutCruiseRequest request) {
        CruisePeriod period = new CruisePeriod(request.from(), request.to());
        CruiseDetails details = new CruiseDetails(
                request.name(),
                period,
                boardOf(request.board()),
                hoursOf(request.sailing()),
                waypointsOf(request.waypoints()));
        return new PutCruiseCommand(id, details);
    }

    public ChangeCruiseCommand changeCruiseCommand(CruiseId id, PatchCruiseRequest request) {
        CruiseChanges changes = new CruiseChanges(
                Optional.ofNullable(request.name()),
                Optional.ofNullable(request.from()),
                Optional.ofNullable(request.to()),
                Optional.ofNullable(request.board()).map(this::boardOf),
                Optional.ofNullable(request.sailing()).map(this::hoursOf),
                Optional.ofNullable(request.waypoints()).map(this::waypointsOf));
        return new ChangeCruiseCommand(id, changes);
    }

    public LogbookEntry logbookEntryOf(LogbookEntryId id, PutLogbookEntryRequest request) {
        if (request.windForce() == null) {
            throw new InvalidSportValueException("sport.validation.wind");
        }
        Wind wind = new Wind(request.windForce(), request.windDirection());
        LogbookNote note = new LogbookNote(request.at(), wind, Optional.ofNullable(request.course()), request.text());
        return new LogbookEntry(id, note);
    }

    private CruiseBoard boardOf(CruiseBoardRequest request) {
        if (request == null) {
            throw new InvalidSportValueException("sport.validation.cruiseRole");
        }
        return new CruiseBoard(request.yacht(), request.role(), request.skipper(), request.crew());
    }

    private SailingHours hoursOf(SailingHoursRequest request) {
        if (request == null) {
            return new SailingHours(Optional.empty(), Optional.empty());
        }
        return new SailingHours(Optional.ofNullable(request.hours()), Optional.ofNullable(request.nightHours()));
    }

    private List<Waypoint> waypointsOf(List<WaypointRequest> requests) {
        if (requests == null) {
            return List.of();
        }
        return requests.stream().map(this::waypointOf).toList();
    }

    private Waypoint waypointOf(WaypointRequest request) {
        if (request == null || request.latitude() == null || request.longitude() == null) {
            throw new InvalidSportValueException("sport.validation.waypoint");
        }
        return new Waypoint(request.latitude(), request.longitude(), request.name());
    }
}
