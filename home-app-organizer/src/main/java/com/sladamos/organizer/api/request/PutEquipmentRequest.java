package com.sladamos.organizer.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

@Schema(name = "PutOrganizerEquipmentRequest")
public record PutEquipmentRequest(
        String name, String model, String serialNumber, String description, LocalDate boughtOn, String manualLink) {}
