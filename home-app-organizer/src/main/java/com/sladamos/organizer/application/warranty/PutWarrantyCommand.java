package com.sladamos.organizer.application.warranty;

import com.sladamos.organizer.domain.warranty.WarrantyDetails;
import com.sladamos.organizer.domain.warranty.WarrantyId;
import com.sladamos.organizer.domain.warranty.WarrantyTerm;

public record PutWarrantyCommand(WarrantyId id, WarrantyDetails details, WarrantyTerm term) {}
