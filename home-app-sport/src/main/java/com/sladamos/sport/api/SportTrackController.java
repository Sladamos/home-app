package com.sladamos.sport.api;

import com.sladamos.sport.api.request.PutTrackRequest;
import com.sladamos.sport.application.PutOutcome;
import com.sladamos.sport.application.trail.PutTrackCommand;
import com.sladamos.sport.application.trail.SportTrackService;
import com.sladamos.sport.application.trail.TrackPointView;
import com.sladamos.sport.application.trail.TrackView;
import com.sladamos.sport.domain.trail.TrackId;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/sport/tracks", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Sport tracks")
public class SportTrackController {

    private static final MediaType GPX = MediaType.parseMediaType("application/gpx+xml");

    private final SportTrackService sportTrackService;
    private final SportTrailRequestMapper sportTrailRequestMapper;

    public SportTrackController(SportTrackService sportTrackService, SportTrailRequestMapper sportTrailRequestMapper) {
        this.sportTrackService = sportTrackService;
        this.sportTrailRequestMapper = sportTrailRequestMapper;
    }

    @GetMapping("/{id}")
    public TrackView sportTrack(@PathVariable UUID id) {
        return sportTrackService.track(new TrackId(id));
    }

    @GetMapping("/{id}/points")
    public List<TrackPointView> sportTrackPoints(@PathVariable UUID id) {
        return sportTrackService.points(new TrackId(id));
    }

    @GetMapping(path = "/{id}/gpx", produces = "application/gpx+xml")
    public ResponseEntity<byte[]> sportTrackGpx(@PathVariable UUID id) {
        byte[] file = sportTrackService.file(new TrackId(id));
        ContentDisposition disposition =
                ContentDisposition.attachment().filename(id + ".gpx").build();
        return ResponseEntity.ok()
                .contentType(GPX)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(file);
    }

    @PutMapping("/{id}")
    @ApiResponse(responseCode = "201", description = "Track stored, never changed later")
    @ApiResponse(responseCode = "200", description = "Track was already stored")
    public ResponseEntity<TrackView> putSportTrack(@PathVariable UUID id, @RequestBody PutTrackRequest request) {
        TrackId trackId = new TrackId(id);
        PutTrackCommand command = sportTrailRequestMapper.putTrackCommand(trackId, request);
        PutOutcome outcome = sportTrackService.put(command);
        TrackView view = sportTrackService.track(trackId);
        HttpStatus status = outcome == PutOutcome.CREATED ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(view);
    }
}
