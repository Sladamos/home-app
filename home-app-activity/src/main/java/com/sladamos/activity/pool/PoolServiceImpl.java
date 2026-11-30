package com.sladamos.activity.pool;

import com.sladamos.activity.pool.model.PoolObj;
import com.sladamos.activity.pool.model.PoolSegmentObj;
import com.sladamos.activity.pool.model.entity.PoolEntity;
import com.sladamos.activity.pool.model.entity.PoolSegmentEntity;
import com.sladamos.common.exception.RuntimeValidationException;
import com.sladamos.common.exception.ValidationException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@AllArgsConstructor
public class PoolServiceImpl implements PoolService {

    private final PoolRepository poolRepository;

    private final Validator validator;

    @Override
    public List<PoolObj> getAllPools() {
        log.info("Fetching all pools from the repository");
        return poolRepository.findAll().stream().map(PoolObj::new).toList();
    }

    @Override
    public List<PoolSegmentEntity> createPoolSegments(List<PoolSegmentObj> segments) throws RuntimeValidationException {
        return segments.stream()
                .map(segment -> {
                    String poolName = segment.getPoolName();
                    PoolEntity pool =
                            poolRepository.findByName(poolName).orElseGet(() -> this.createPoolFromSegment(segment));
                    PoolSegmentEntity poolSegment = fromPoolSegmentObj(segment);
                    poolSegment.setPool(pool);
                    return poolSegment;
                })
                .toList();
    }

    private PoolEntity createPoolFromSegment(PoolSegmentObj segment) throws RuntimeValidationException {
        String poolName = segment.getPoolName();
        log.info("Creating new pool for segment: [poolName: {}]", poolName);
        PoolObj newPool = PoolObj.builder()
                .name(poolName)
                .defaultLength(segment.getPoolLength())
                .location(segment.getPoolLocation())
                .build();
        log.info("Creating new pool: [id: {}, name: {}]", newPool.getId(), newPool.getName());
        return processAndSavePool(newPool);
    }

    private PoolEntity processAndSavePool(PoolObj poolObj) throws RuntimeValidationException {
        PoolEntity pool = fromPoolObj(poolObj);
        Set<ConstraintViolation<PoolEntity>> violations = validator.validate(pool);
        if (!violations.isEmpty()) {
            log.error("Validation errors occurred for pool: [id: {}, name: {}]", pool.getId(), pool.getName());
            throw new RuntimeValidationException(new ValidationException(violations));
        }
        return poolRepository.saveAndFlush(pool);
    }

    private PoolEntity fromPoolObj(PoolObj pool) {
        return PoolEntity.builder()
                .id(UUID.randomUUID())
                .name(pool.getName())
                .location(pool.getLocation())
                .defaultLength(pool.getDefaultLength())
                .build();
    }

    private PoolSegmentEntity fromPoolSegmentObj(PoolSegmentObj poolSegment) {
        return PoolSegmentEntity.builder()
                .numberOfPools(poolSegment.getNumberOfPools())
                .poolLength(poolSegment.getPoolLength())
                .swimmingStyle(poolSegment.getSwimmingStyle())
                .build();
    }
}
