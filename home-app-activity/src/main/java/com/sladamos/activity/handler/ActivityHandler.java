package com.sladamos.activity.handler;

import com.sladamos.activity.model.ActivityObj;
import com.sladamos.activity.model.entity.ActivityEntity;
import com.sladamos.activity.model.entity.ActivityType;

public interface ActivityHandler {
    ActivityType supportedActivity();

    ActivityEntity handle(ActivityObj activity);
}
