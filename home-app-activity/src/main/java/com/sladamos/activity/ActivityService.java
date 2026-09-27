package com.sladamos.activity;

import com.sladamos.activity.model.ActivityObj;
import com.sladamos.activity.model.entity.ActivityType;
import com.sladamos.common.exception.DuplicationException;
import com.sladamos.common.exception.NotFoundException;
import com.sladamos.common.exception.ValidationException;

import java.util.List;
import java.util.UUID;

public interface ActivityService {
    List<ActivityObj> getAllActivities();

    List<ActivityObj> getActivitiesByActivityType(ActivityType activityType);

    ActivityObj getActivityById(UUID id) throws NotFoundException;

    void createActivity(ActivityObj activity) throws ValidationException;

    void updateActivity(ActivityObj book) throws ValidationException;

    ActivityObj duplicateActivity(UUID id) throws NotFoundException, ValidationException, DuplicationException;

    void deleteActivity(UUID id) throws NotFoundException;
}
