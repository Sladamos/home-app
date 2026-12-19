package com.sladamos.organizer.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

@Schema(name = "PutOrganizerEquipmentEntryRequest")
public record PutEquipmentEntryRequest(LocalDate day, String text) {}
