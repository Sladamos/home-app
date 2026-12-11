package com.sladamos.finance.domain.operation;

import com.sladamos.finance.domain.MoneyAmount;
import com.sladamos.finance.domain.exception.InvalidFinanceValueException;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public record Purchase(String shop, Set<ExpenseMarker> markers, List<ExpensePart> parts) {

    public static final int MAX_PARTS = 100;

    public static final int MAX_SHOP_LENGTH = 100;

    public Purchase {
        if (parts == null || parts.isEmpty() || parts.size() > MAX_PARTS) {
            throw new InvalidFinanceValueException("finance.validation.parts");
        }
        shop = shop == null ? "" : shop.strip();
        if (shop.length() > MAX_SHOP_LENGTH) {
            throw new InvalidFinanceValueException("finance.validation.text");
        }
        parts = List.copyOf(parts);
        markers = markers == null ? Set.of() : Collections.unmodifiableSet(new TreeSet<>(markers));
        long cents = parts.stream().mapToLong(part -> part.amount().cents()).sum();
        new MoneyAmount(cents);
    }

    public MoneyAmount total() {
        long cents = parts.stream().mapToLong(part -> part.amount().cents()).sum();
        return new MoneyAmount(cents);
    }
}
