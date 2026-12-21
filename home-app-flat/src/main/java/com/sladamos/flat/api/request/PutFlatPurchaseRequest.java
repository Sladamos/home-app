package com.sladamos.flat.api.request;

import com.sladamos.flat.domain.purchase.PurchaseStep;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.Set;

@Schema(
        requiredProperties = {
            "price",
            "contribution",
            "saved",
            "monthlySaving",
            "interest",
            "years",
            "extraCosts",
            "doneSteps"
        })
public record PutFlatPurchaseRequest(
        int price,
        int contribution,
        int saved,
        int monthlySaving,
        BigDecimal interest,
        int years,
        BigDecimal extraCosts,
        Set<PurchaseStep> doneSteps) {}
