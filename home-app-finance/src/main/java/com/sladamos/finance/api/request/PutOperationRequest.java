package com.sladamos.finance.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

@Schema(name = "PutFinanceOperationRequest")
public record PutOperationRequest(LocalDate date, String title, String description, MoneyFlowRequest flow) {}
