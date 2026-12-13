package com.sladamos.finance.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

@Schema(name = "PutFinanceGoalRequest")
public record PutGoalRequest(String name, Long target, LocalDate startDate, LocalDate deadline) {}
