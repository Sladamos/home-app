package com.sladamos.sport.application.sailing;

import com.sladamos.sport.domain.sailing.CruiseId;
import com.sladamos.sport.domain.sailing.LogbookEntry;

public record PutLogbookEntryCommand(CruiseId cruiseId, LogbookEntry entry) {}
