package com.sladamos.activity;

import com.sladamos.activity.handler.ActivityHandler;
import com.sladamos.activity.model.ActivityObj;
import com.sladamos.activity.model.entity.ActivityEntity;
import com.sladamos.activity.model.entity.ActivityType;
import com.sladamos.common.exception.NotFoundException;
import com.sladamos.common.exception.ValidationException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class ActivityServiceImpl implements ActivityService {

    private final ActivityRepository activityRepository;

    private final Validator validator;

    private final Map<ActivityType, ActivityHandler> handlers;

    public ActivityServiceImpl(
            ActivityRepository activityRepository, Validator validator, List<ActivityHandler> handlerList) {
        this.activityRepository = activityRepository;
        this.validator = validator;
        this.handlers = handlerList.stream().collect(Collectors.toMap(ActivityHandler::supportedActivity, h -> h));
    }

    @Override
    public List<ActivityObj> getAllActivities() {
        log.info("Fetching all activities from the repository");
        return activityRepository.findAll().stream().map(ActivityObj::new).toList();
    }

    @Override
    public List<ActivityObj> getActivitiesByActivityType(ActivityType activityType) {
        log.info("Fetching activities from the repository: [activityType: {}]", activityType);
        return activityRepository.findAllByActivityType(activityType).stream()
                .map(ActivityObj::new)
                .toList();
    }

    @Override
    public ActivityObj getActivityById(UUID id) throws NotFoundException {
        log.info("Fetching activity: [id: {}]", id);
        ActivityEntity entity = findById(id);
        return new ActivityObj(entity);
    }

    @Override
    @Transactional
    public void createActivity(ActivityObj activity) throws ValidationException {
        log.info("Creating activity: [activity: {}]", activity);
        processAndSaveActivity(activity);
    }

    @Override
    @Transactional
    public void updateActivity(ActivityObj activity) throws ValidationException {
        log.info(
                "Updating activity: [id: {}, activityType: {}, activityDate: {}]",
                activity.getId(),
                activity.getActivityType(),
                activity.getActivityDate());
        processAndSaveActivity(activity);
    }

    @Override
    @Transactional
    public ActivityObj duplicateActivity(UUID id) throws NotFoundException, ValidationException {
        ActivityEntity sourceActivity = findById(id);
        log.info(
                "Duplicating activity: [id: {}, activityType: {}, activityDate: {}]",
                sourceActivity.getId(),
                sourceActivity.getActivityType(),
                sourceActivity.getActivityDate());
        throw new UnsupportedOperationException("Not supported yet.");
        /*
        //TODO - deep copy or remove
        ActivityEntity duplicatedActivity = sourceActivity.toBuilder()
                .id(UUID.randomUUID())
                .build();
        return processAndSaveActivity(duplicatedActivity);*/
    }

    @Override
    @Transactional
    public void deleteActivity(UUID id) throws NotFoundException {
        log.info("Deleting activity with id: {}", id);
        ActivityEntity activity = findById(id);
        activityRepository.delete(activity);
        log.info("Activity successfully deleted: [id: {}]", id);
    }

    private void processAndSaveActivity(ActivityObj activity) throws ValidationException {
        log.info(
                "Executing handler for activity: [id: {}, activityType: {}, activityDate: {}]",
                activity.getId(),
                activity.getActivityType(),
                activity.getActivityDate());
        ActivityEntity entity = handlers.get(activity.getActivityType()).handle(activity);
        log.info(
                "Validating activity: [id: {}, activityType: {}, activityDate: {}]",
                activity.getId(),
                activity.getActivityType(),
                activity.getActivityDate());
        Set<ConstraintViolation<ActivityEntity>> violations = validator.validate(entity);
        if (!violations.isEmpty()) {
            log.error(
                    "Validation errors occurred for activity: [id: {}, activityType: {}, activityDate: {}]",
                    activity.getId(),
                    activity.getActivityType(),
                    activity.getActivityDate());
            throw new ValidationException(violations);
        }
        activityRepository.save(entity);
    }

    private ActivityEntity findById(UUID id) throws NotFoundException {
        return activityRepository
                .findById(id)
                .orElseThrow(() -> new NotFoundException("Activity not found with id: " + id));
    }
}
