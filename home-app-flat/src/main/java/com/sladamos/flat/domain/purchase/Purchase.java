package com.sladamos.flat.domain.purchase;

import com.sladamos.flat.domain.exception.InvalidFlatValueException;
import java.math.BigDecimal;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public record Purchase(
        int price,
        PurchaseSavings savings,
        PurchaseCredit credit,
        BigDecimal extraCosts,
        Set<PurchaseStep> doneSteps) {

    private static final int HIGHEST_AMOUNT = 100_000_000;

    private static final int LONGEST_CREDIT = 50;

    private static final BigDecimal HIGHEST_PERCENT = BigDecimal.valueOf(50);

    public Purchase {
        doneSteps = Set.copyOf(doneSteps);
        boolean amountsPossible = IntStream.of(price, savings.contribution(), savings.saved(), savings.monthly())
                .allMatch(amount -> amount >= 0 && amount <= HIGHEST_AMOUNT);
        boolean percentsPossible = Stream.of(credit.interest(), extraCosts)
                .allMatch(percent -> percent.signum() >= 0 && percent.compareTo(HIGHEST_PERCENT) <= 0);
        boolean yearsPossible = credit.years() > 0 && credit.years() <= LONGEST_CREDIT;
        if (!amountsPossible || !percentsPossible || !yearsPossible) {
            throw new InvalidFlatValueException("flat.validation.purchase");
        }
    }
}
