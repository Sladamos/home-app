package com.sladamos.sport.infrastructure.persistence;

import com.sladamos.sport.domain.chess.ChessAccountRepository;
import com.sladamos.sport.domain.chess.ChessLogin;
import com.sladamos.sport.domain.contents.GymContents;
import com.sladamos.sport.domain.contents.SportContents;
import com.sladamos.sport.domain.contents.SportContentsRepository;
import com.sladamos.sport.domain.contents.TrailContents;
import com.sladamos.sport.domain.health.BloodPressureMeasurement;
import com.sladamos.sport.domain.health.BloodPressureRepository;
import com.sladamos.sport.domain.health.WeightMeasurement;
import com.sladamos.sport.domain.health.WeightRepository;
import com.sladamos.sport.domain.sailing.Cruise;
import com.sladamos.sport.domain.sailing.CruiseRepository;
import com.sladamos.sport.domain.swim.Swim;
import com.sladamos.sport.domain.swim.SwimRepository;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class JpaSportContentsRepository implements SportContentsRepository {

    private static final List<String> STATEMENTS_CLEARING_TABLES = List.of(
            "DELETE FROM sport.setting",
            "DELETE FROM sport.logbook_entry",
            "DELETE FROM sport.cruise_waypoint",
            "DELETE FROM sport.cruise",
            "DELETE FROM sport.trip",
            "DELETE FROM sport.route",
            "DELETE FROM sport.swim",
            "DELETE FROM sport.weight",
            "DELETE FROM sport.blood_pressure",
            "DELETE FROM sport.workout_set",
            "DELETE FROM sport.workout_exercise",
            "DELETE FROM sport.workout",
            "DELETE FROM sport.plan_exercise",
            "DELETE FROM sport.plan_day",
            "DELETE FROM sport.training_plan",
            "DELETE FROM sport.exercise");

    private final EntityManager entityManager;
    private final SwimRepository swimRepository;
    private final WeightRepository weightRepository;
    private final BloodPressureRepository bloodPressureRepository;
    private final GymRepositories gymRepositories;
    private final TrailRepositories trailRepositories;
    private final CruiseRepository cruiseRepository;
    private final ChessAccountRepository chessAccountRepository;

    public JpaSportContentsRepository(
            EntityManager entityManager,
            SwimRepository swimRepository,
            WeightRepository weightRepository,
            BloodPressureRepository bloodPressureRepository,
            GymRepositories gymRepositories,
            TrailRepositories trailRepositories,
            CruiseRepository cruiseRepository,
            ChessAccountRepository chessAccountRepository) {
        this.entityManager = entityManager;
        this.swimRepository = swimRepository;
        this.weightRepository = weightRepository;
        this.bloodPressureRepository = bloodPressureRepository;
        this.gymRepositories = gymRepositories;
        this.trailRepositories = trailRepositories;
        this.cruiseRepository = cruiseRepository;
        this.chessAccountRepository = chessAccountRepository;
    }

    @Override
    public SportContents current() {
        List<Swim> swims = swimRepository.all();
        List<WeightMeasurement> weights = weightRepository.all();
        List<BloodPressureMeasurement> bloodPressures = bloodPressureRepository.all();
        GymContents gym = gymRepositories.current();
        TrailContents trails = trailRepositories.current();
        List<Cruise> cruises = cruiseRepository.all();
        Optional<ChessLogin> chessLogin = chessAccountRepository.login();
        return new SportContents(swims, weights, bloodPressures, gym, trails, cruises, chessLogin);
    }

    @Override
    public void replace(SportContents contents) {
        entityManager.flush();
        STATEMENTS_CLEARING_TABLES.forEach(
                statement -> entityManager.createNativeQuery(statement).executeUpdate());
        entityManager.clear();
        contents.swims().forEach(swimRepository::save);
        contents.weights().forEach(weightRepository::save);
        contents.bloodPressures().forEach(bloodPressureRepository::save);
        gymRepositories.saveAll(contents.gym());
        trailRepositories.saveAll(contents.trails());
        contents.cruises().forEach(cruiseRepository::save);
        contents.chessLogin().ifPresent(chessAccountRepository::save);
    }
}
