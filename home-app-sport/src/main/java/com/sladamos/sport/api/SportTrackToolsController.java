package com.sladamos.sport.api;

import com.sladamos.sport.api.request.PutTrackRequest;
import com.sladamos.sport.api.request.RoutingRequest;
import com.sladamos.sport.application.trail.ImportedTrackView;
import com.sladamos.sport.application.trail.MapSettingsView;
import com.sladamos.sport.application.trail.RouteAlongCommand;
import com.sladamos.sport.application.trail.SportMapSettingsService;
import com.sladamos.sport.application.trail.SportTrackImportService;
import com.sladamos.sport.application.trail.SportTrailRoutingService;
import com.sladamos.sport.application.trail.TrackPointView;
import com.sladamos.sport.domain.trail.TrackLine;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/sport", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Sport track tools")
public class SportTrackToolsController {

    private final SportTrackImportService sportTrackImportService;
    private final SportTrailRoutingService sportTrailRoutingService;
    private final SportMapSettingsService sportMapSettingsService;
    private final SportTrailRequestMapper sportTrailRequestMapper;

    public SportTrackToolsController(
            SportTrackImportService sportTrackImportService,
            SportTrailRoutingService sportTrailRoutingService,
            SportMapSettingsService sportMapSettingsService,
            SportTrailRequestMapper sportTrailRequestMapper) {
        this.sportTrackImportService = sportTrackImportService;
        this.sportTrailRoutingService = sportTrailRoutingService;
        this.sportMapSettingsService = sportMapSettingsService;
        this.sportTrailRequestMapper = sportTrailRequestMapper;
    }

    @PostMapping(path = "/track-imports", consumes = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    public ImportedTrackView importSportTrack(@RequestBody byte[] file) {
        return sportTrackImportService.read(file);
    }

    @PostMapping(path = "/routing", consumes = MediaType.APPLICATION_JSON_VALUE)
    public List<TrackPointView> routeSportTrail(@RequestBody RoutingRequest request) {
        RouteAlongCommand command = sportTrailRequestMapper.routeAlongCommand(request);
        return sportTrailRoutingService.along(command);
    }

    @PostMapping(path = "/heights", consumes = MediaType.APPLICATION_JSON_VALUE)
    public List<TrackPointView> fillSportHeights(@RequestBody PutTrackRequest request) {
        TrackLine line = sportTrailRequestMapper.lineOf(request.points());
        return sportTrailRoutingService.heights(line);
    }

    @GetMapping("/map-settings")
    public MapSettingsView sportMapSettings() {
        return sportMapSettingsService.settings();
    }
}
