package com.sladamos.sport.application.sailing;

import com.sladamos.sport.domain.sailing.Cruise;
import com.sladamos.sport.domain.sailing.CruiseBoard;
import com.sladamos.sport.domain.sailing.CruiseDetails;
import com.sladamos.sport.domain.sailing.LogbookEntry;
import com.sladamos.sport.domain.sailing.LogbookNote;
import com.sladamos.sport.domain.sailing.SailingHours;
import com.sladamos.sport.domain.sailing.Waypoint;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class SailingViewMapper {

    public CruiseView cruiseViewOf(Cruise cruise) {
        CruiseDetails details = cruise.details();
        CruiseBoard board = details.board();
        SailingHours hours = details.hours();
        List<WaypointView> waypoints =
                details.waypoints().stream().map(this::waypointViewOf).toList();
        List<LogbookEntryView> logbook =
                cruise.logbook().stream().map(this::entryViewOf).toList();
        return new CruiseView(
                cruise.id().value(),
                details.name(),
                details.period().from(),
                details.period().to(),
                board.yacht(),
                board.role(),
                board.skipper(),
                board.crew(),
                hours.total().orElse(null),
                hours.atNight().orElse(null),
                waypoints,
                logbook);
    }

    public TrashedCruiseView trashedCruiseViewOf(Cruise cruise) {
        CruiseDetails details = cruise.details();
        return new TrashedCruiseView(
                cruise.id().value(),
                details.name(),
                details.period().from(),
                details.period().to(),
                cruise.trash().trashedOn().orElseThrow(),
                cruise.trash().purgedOn().orElseThrow());
    }

    private WaypointView waypointViewOf(Waypoint waypoint) {
        return new WaypointView(waypoint.latitude(), waypoint.longitude(), waypoint.name());
    }

    private LogbookEntryView entryViewOf(LogbookEntry entry) {
        LogbookNote note = entry.note();
        return new LogbookEntryView(
                entry.id().value(),
                note.at(),
                note.wind().force(),
                note.wind().direction(),
                note.course().orElse(null),
                note.text());
    }
}
