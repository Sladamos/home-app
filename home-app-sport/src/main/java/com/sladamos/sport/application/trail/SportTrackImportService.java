package com.sladamos.sport.application.trail;

import com.sladamos.sport.domain.trail.ImportedTrack;
import com.sladamos.sport.domain.trail.TrackImport;
import org.springframework.stereotype.Service;

@Service
public class SportTrackImportService {

    private final TrackImport trackImport;
    private final TrailViewMapper trailViewMapper;

    public SportTrackImportService(TrackImport trackImport, TrailViewMapper trailViewMapper) {
        this.trackImport = trackImport;
        this.trailViewMapper = trailViewMapper;
    }

    public ImportedTrackView read(byte[] file) {
        ImportedTrack imported = trackImport.read(file);
        return trailViewMapper.importedViewOf(imported);
    }
}
