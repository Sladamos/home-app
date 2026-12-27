package com.sladamos.sport.application.sailing;

import com.sladamos.sport.domain.sailing.CruiseDetails;
import com.sladamos.sport.domain.sailing.CruiseId;

public record PutCruiseCommand(CruiseId id, CruiseDetails details) {}
