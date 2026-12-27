package com.sladamos.sport.infrastructure.backup;

import com.sladamos.sport.application.backup.SportBackup;
import com.sladamos.sport.domain.chess.ChessLogin;
import com.sladamos.sport.domain.contents.GymContents;
import com.sladamos.sport.domain.contents.SportContents;
import com.sladamos.sport.domain.contents.TrailContents;
import com.sladamos.sport.domain.health.BloodPressureDetails;
import com.sladamos.sport.domain.health.BloodPressureId;
import com.sladamos.sport.domain.health.BloodPressureMeasurement;
import com.sladamos.sport.domain.health.BloodPressureReading;
import com.sladamos.sport.domain.health.Weight;
import com.sladamos.sport.domain.health.WeightDetails;
import com.sladamos.sport.domain.health.WeightId;
import com.sladamos.sport.domain.health.WeightMeasurement;
import com.sladamos.sport.domain.sailing.Cruise;
import com.sladamos.sport.domain.swim.Swim;
import com.sladamos.sport.domain.swim.SwimDetails;
import com.sladamos.sport.domain.swim.SwimEffort;
import com.sladamos.sport.domain.swim.SwimId;
import com.sladamos.sport.domain.swim.SwimPlace;
import com.sladamos.sport.domain.trail.TrackFile;
import com.sladamos.sport.domain.trash.TrashMark;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class SportBackupDocumentMapper {

    private final GymBackupDocumentMapper gymBackupDocumentMapper;
    private final TrailBackupDocumentMapper trailBackupDocumentMapper;
    private final SailingBackupDocumentMapper sailingBackupDocumentMapper;

    public SportBackupDocumentMapper(
            GymBackupDocumentMapper gymBackupDocumentMapper,
            TrailBackupDocumentMapper trailBackupDocumentMapper,
            SailingBackupDocumentMapper sailingBackupDocumentMapper) {
        this.gymBackupDocumentMapper = gymBackupDocumentMapper;
        this.trailBackupDocumentMapper = trailBackupDocumentMapper;
        this.sailingBackupDocumentMapper = sailingBackupDocumentMapper;
    }

    public static final int FORMAT_VERSION = 1;

    public SportBackupDocument documentOf(SportBackup backup) {
        SportContents contents = backup.contents();
        List<SwimBackupDocument> swims =
                contents.swims().stream().map(this::swimDocument).toList();
        List<WeightBackupDocument> weights =
                contents.weights().stream().map(this::weightDocument).toList();
        List<BloodPressureBackupDocument> bloodPressures = contents.bloodPressures().stream()
                .map(this::bloodPressureDocument)
                .toList();
        GymContents gym = contents.gym();
        TrailContents trails = contents.trails();
        return new SportBackupDocument(
                FORMAT_VERSION,
                backup.createdAt(),
                swims,
                weights,
                bloodPressures,
                gymBackupDocumentMapper.exerciseDocuments(gym),
                gymBackupDocumentMapper.planDocuments(gym),
                gymBackupDocumentMapper.workoutDocuments(gym),
                trailBackupDocumentMapper.trackDocuments(trails),
                trailBackupDocumentMapper.routeDocuments(trails),
                trailBackupDocumentMapper.tripDocuments(trails),
                sailingBackupDocumentMapper.cruiseDocuments(contents.cruises()),
                contents.chessLogin().map(ChessLogin::value).orElse(null));
    }

    public SportBackup backupOf(SportBackupDocument document, List<TrackFile> trackFiles) {
        List<Swim> swims = document.swims().stream().map(this::swim).toList();
        List<WeightMeasurement> weights =
                document.weights().stream().map(this::weight).toList();
        List<BloodPressureMeasurement> bloodPressures =
                document.bloodPressures().stream().map(this::bloodPressure).toList();
        GymContents gym = gymBackupDocumentMapper.gymOf(document);
        TrailContents trails = trailBackupDocumentMapper.trailsOf(document);
        List<Cruise> cruises = sailingBackupDocumentMapper.cruisesOf(document);
        Optional<ChessLogin> chessLogin =
                Optional.ofNullable(document.chessLogin()).map(ChessLogin::new);
        SportContents contents = new SportContents(swims, weights, bloodPressures, gym, trails, cruises, chessLogin);
        return new SportBackup(document.createdAt(), contents, trackFiles);
    }

    private SwimBackupDocument swimDocument(Swim swim) {
        SwimDetails details = swim.details();
        return new SwimBackupDocument(
                swim.id().value(),
                details.day(),
                details.place().name(),
                details.place().poolLength().orElse(null),
                details.effort().distance(),
                details.effort().durationSeconds(),
                details.style(),
                details.note(),
                swim.trash().trashedOn().orElse(null));
    }

    private Swim swim(SwimBackupDocument document) {
        SwimPlace place = new SwimPlace(document.place(), Optional.ofNullable(document.poolLength()));
        SwimEffort effort = new SwimEffort(document.distance(), document.durationSeconds());
        SwimDetails details = new SwimDetails(document.day(), place, effort, document.style(), document.note());
        TrashMark trash = new TrashMark(Optional.ofNullable(document.trashedOn()));
        return new Swim(new SwimId(document.id()), details, trash);
    }

    private WeightBackupDocument weightDocument(WeightMeasurement measurement) {
        WeightDetails details = measurement.details();
        return new WeightBackupDocument(
                measurement.id().value(),
                details.day(),
                details.weight().grams(),
                measurement.trash().trashedOn().orElse(null));
    }

    private WeightMeasurement weight(WeightBackupDocument document) {
        WeightDetails details = new WeightDetails(document.day(), new Weight(document.grams()));
        TrashMark trash = new TrashMark(Optional.ofNullable(document.trashedOn()));
        return new WeightMeasurement(new WeightId(document.id()), details, trash);
    }

    private BloodPressureBackupDocument bloodPressureDocument(BloodPressureMeasurement measurement) {
        BloodPressureDetails details = measurement.details();
        BloodPressureReading reading = details.reading();
        return new BloodPressureBackupDocument(
                measurement.id().value(),
                details.measuredAt(),
                reading.systolic(),
                reading.diastolic(),
                reading.pulse().orElse(null),
                measurement.trash().trashedOn().orElse(null));
    }

    private BloodPressureMeasurement bloodPressure(BloodPressureBackupDocument document) {
        BloodPressureReading reading = new BloodPressureReading(
                document.systolic(), document.diastolic(), Optional.ofNullable(document.pulse()));
        BloodPressureDetails details = new BloodPressureDetails(document.measuredAt(), reading);
        TrashMark trash = new TrashMark(Optional.ofNullable(document.trashedOn()));
        return new BloodPressureMeasurement(new BloodPressureId(document.id()), details, trash);
    }
}
