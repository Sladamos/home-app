package com.sladamos.sport.application.sailing;

import com.sladamos.sport.domain.sailing.CruiseChanges;
import com.sladamos.sport.domain.sailing.CruiseId;

public record ChangeCruiseCommand(CruiseId id, CruiseChanges changes) {}
