package com.sladamos.sport.application.swim;

import com.sladamos.sport.domain.swim.SwimDetails;
import com.sladamos.sport.domain.swim.SwimId;

public record PutSwimCommand(SwimId id, SwimDetails details) {}
