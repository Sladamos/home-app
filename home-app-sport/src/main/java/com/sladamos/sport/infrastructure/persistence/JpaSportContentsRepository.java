package com.sladamos.sport.infrastructure.persistence;

import com.sladamos.sport.domain.contents.SportContents;
import com.sladamos.sport.domain.contents.SportContentsRepository;
import com.sladamos.sport.domain.health.BloodPressureMeasurement;
import com.sladamos.sport.domain.health.BloodPressureRepository;
import com.sladamos.sport.domain.health.WeightMeasurement;
import com.sladamos.sport.domain.health.WeightRepository;
import com.sladamos.sport.domain.swim.Swim;
import com.sladamos.sport.domain.swim.SwimRepository;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
public class JpaSportContentsRepository implements SportContentsRepository {

    private static final List<String> STATEMENTS_CLEARING_TABLES =
            List.of("DELETE FROM sport.swim", "DELETE FROM sport.weight", "DELETE FROM sport.blood_pressure");

    private final EntityManager entityManager;
    private final SwimRepository swimRepository;
    private final WeightRepository weightRepository;
    private final BloodPressureRepository bloodPressureRepository;

    public JpaSportContentsRepository(
            EntityManager entityManager,
            SwimRepository swimRepository,
            WeightRepository weightRepository,
            BloodPressureRepository bloodPressureRepository) {
        this.entityManager = entityManager;
        this.swimRepository = swimRepository;
        this.weightRepository = weightRepository;
        this.bloodPressureRepository = bloodPressureRepository;
    }

    @Override
    public SportContents current() {
        List<Swim> swims = swimRepository.all();
        List<WeightMeasurement> weights = weightRepository.all();
        List<BloodPressureMeasurement> bloodPressures = bloodPressureRepository.all();
        return new SportContents(swims, weights, bloodPressures);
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
    }
}
