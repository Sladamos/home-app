package com.sladamos.finance.application.phone;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.UUID;

@Schema(
        name = "FinancePhoneExpenseView",
        requiredProperties = {"id", "text", "writtenOn"})
public record PhoneExpenseView(UUID id, String text, LocalDate writtenOn) {}
