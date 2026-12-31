package com.sladamos.trips.application.stay;

import com.sladamos.trips.domain.stay.StayId;

public record ChangeStayCommand(StayId id, StayChanges changes) {}
