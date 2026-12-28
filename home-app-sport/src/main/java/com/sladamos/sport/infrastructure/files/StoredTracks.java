package com.sladamos.sport.infrastructure.files;

import com.sladamos.sport.domain.trail.TrackId;
import com.sladamos.sport.domain.trail.TrackLine;
import com.sladamos.sport.domain.trail.TrackStorage;
import com.sladamos.sport.infrastructure.gpx.GpxTrackFormat;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class StoredTracks implements TrackStorage {

    private final SportFiles sportFiles;
    private final GpxTrackFormat gpxTrackFormat;

    public StoredTracks(SportFiles sportFiles, GpxTrackFormat gpxTrackFormat) {
        this.sportFiles = sportFiles;
        this.gpxTrackFormat = gpxTrackFormat;
    }

    @Override
    public void store(TrackId id, TrackLine line) {
        byte[] file = gpxTrackFormat.write(line);
        storeFile(id, file);
    }

    @Override
    public void storeFile(TrackId id, byte[] file) {
        sportFiles.write(nameOf(id), file);
    }

    @Override
    public Optional<TrackLine> line(TrackId id) {
        Optional<byte[]> file = file(id);
        return file.map(gpxTrackFormat::line);
    }

    @Override
    public Optional<byte[]> file(TrackId id) {
        return sportFiles.read(nameOf(id));
    }

    @Override
    public void remove(TrackId id) {
        sportFiles.delete(nameOf(id));
    }

    private String nameOf(TrackId id) {
        return "tracks/" + id.value() + ".gpx";
    }
}
