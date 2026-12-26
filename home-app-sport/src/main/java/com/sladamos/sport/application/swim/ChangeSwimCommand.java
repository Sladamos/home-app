package com.sladamos.sport.application.swim;

import com.sladamos.sport.domain.swim.SwimChanges;
import com.sladamos.sport.domain.swim.SwimId;

public record ChangeSwimCommand(SwimId id, SwimChanges changes) {}
