package com.sladamos.flat.application.preference;

import com.sladamos.flat.domain.purchase.PurchaseStep;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.List;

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
public record FlatPurchaseView(
        int price,
        int contribution,
        int saved,
        int monthlySaving,
        BigDecimal interest,
        int years,
        BigDecimal extraCosts,
        List<PurchaseStep> doneSteps) {}
