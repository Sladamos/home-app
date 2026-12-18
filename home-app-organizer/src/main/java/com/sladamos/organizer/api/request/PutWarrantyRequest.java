package com.sladamos.organizer.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

@Schema(name = "PutOrganizerWarrantyRequest")
public record PutWarrantyRequest(
        String name,
        String shop,
        String description,
        LocalDate boughtOn,
        LocalDate validUntil,
        WarrantyReminderRequest reminder) {}
