package com.sladamos.sport.application.sailing;

import com.sladamos.sport.domain.sailing.CruiseId;
import com.sladamos.sport.domain.sailing.LogbookEntryId;

public record RemoveLogbookEntryCommand(CruiseId cruiseId, LogbookEntryId entryId) {}
