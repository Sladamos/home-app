package com.sladamos.sport.infrastructure.backup;

import com.sladamos.sport.domain.sailing.Cruise;
import com.sladamos.sport.domain.sailing.CruiseBoard;
import com.sladamos.sport.domain.sailing.CruiseDetails;
import com.sladamos.sport.domain.sailing.CruiseId;
import com.sladamos.sport.domain.sailing.CruisePeriod;
import com.sladamos.sport.domain.sailing.LogbookEntry;
import com.sladamos.sport.domain.sailing.LogbookEntryId;
import com.sladamos.sport.domain.sailing.LogbookNote;
import com.sladamos.sport.domain.sailing.SailingHours;
import com.sladamos.sport.domain.sailing.Waypoint;
import com.sladamos.sport.domain.sailing.Wind;
import com.sladamos.sport.domain.trash.TrashMark;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class SailingBackupDocumentMapper {

    public List<CruiseBackupDocument> cruiseDocuments(List<Cruise> cruises) {
        return cruises.stream().map(this::cruiseDocument).toList();
    }

    public List<Cruise> cruisesOf(SportBackupDocument document) {
        return Optional.ofNullable(document.cruises()).orElse(List.of()).stream()
                .map(this::cruise)
                .toList();
    }

    private CruiseBackupDocument cruiseDocument(Cruise cruise) {
        CruiseDetails details = cruise.details();
        CruiseBoard board = details.board();
        List<WaypointBackupDocument> waypoints =
                details.waypoints().stream().map(this::waypointDocument).toList();
        List<LogbookEntryBackupDocument> logbook =
                cruise.logbook().stream().map(this::entryDocument).toList();
        return new CruiseBackupDocument(
                cruise.id().value(),
                details.name(),
                details.period().from(),
                details.period().to(),
                board.yacht(),
                board.role(),
                board.skipper(),
                board.crew(),
                details.hours().total().orElse(null),
                details.hours().atNight().orElse(null),
                waypoints,
                logbook,
                cruise.trash().trashedOn().orElse(null));
    }

    private Cruise cruise(CruiseBackupDocument document) {
        CruisePeriod period = new CruisePeriod(document.from(), document.to());
        CruiseBoard board = new CruiseBoard(document.yacht(), document.role(), document.skipper(), document.crew());
        SailingHours hours =
                new SailingHours(Optional.ofNullable(document.hours()), Optional.ofNullable(document.nightHours()));
        List<Waypoint> waypoints = Optional.ofNullable(document.waypoints()).orElse(List.of()).stream()
                .map(this::waypoint)
                .toList();
        CruiseDetails details = new CruiseDetails(document.name(), period, board, hours, waypoints);
        List<LogbookEntry> logbook = Optional.ofNullable(document.logbook()).orElse(List.of()).stream()
                .map(this::entry)
                .toList();
        TrashMark trash = new TrashMark(Optional.ofNullable(document.trashedOn()));
        return new Cruise(new CruiseId(document.id()), details, logbook, trash);
    }

    private WaypointBackupDocument waypointDocument(Waypoint waypoint) {
        return new WaypointBackupDocument(waypoint.latitude(), waypoint.longitude(), waypoint.name());
    }

    private Waypoint waypoint(WaypointBackupDocument document) {
        return new Waypoint(document.latitude(), document.longitude(), document.name());
    }

    private LogbookEntryBackupDocument entryDocument(LogbookEntry entry) {
        LogbookNote note = entry.note();
        return new LogbookEntryBackupDocument(
                entry.id().value(),
                note.at(),
                note.wind().force(),
                note.wind().direction(),
                note.course().orElse(null),
                note.text());
    }

    private LogbookEntry entry(LogbookEntryBackupDocument document) {
        Wind wind = new Wind(document.windForce(), document.windDirection());
        LogbookNote note =
                new LogbookNote(document.at(), wind, Optional.ofNullable(document.course()), document.text());
        return new LogbookEntry(new LogbookEntryId(document.id()), note);
    }
}
