package com.sladamos.organizer.application.backup;

import com.sladamos.organizer.domain.equipment.Equipment;
import com.sladamos.organizer.domain.equipment.ManualFile;

public record BackedUpManual(Equipment equipment, ManualFile file) {}
