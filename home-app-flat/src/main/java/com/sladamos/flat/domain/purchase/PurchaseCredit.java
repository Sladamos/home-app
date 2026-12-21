package com.sladamos.flat.domain.purchase;

import java.math.BigDecimal;

public record PurchaseCredit(BigDecimal interest, int years) {}
