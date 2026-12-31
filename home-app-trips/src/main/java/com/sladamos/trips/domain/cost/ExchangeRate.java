package com.sladamos.trips.domain.cost;

import com.sladamos.trips.domain.exception.InvalidTripsValueException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Optional;

/** How many złoty one unit of the currency was worth, and on which day the bank said so. */
public record ExchangeRate(BigDecimal zloty, Optional<LocalDate> on) {

    public static final ExchangeRate ZLOTY = new ExchangeRate(BigDecimal.ONE, Optional.empty());

    private static final int SCALE = 6;

    public ExchangeRate {
        if (zloty == null || zloty.signum() <= 0) {
            throw new InvalidTripsValueException("trips.validation.rate");
        }
        zloty = zloty.setScale(SCALE, RoundingMode.HALF_UP);
    }

    public long groszeOf(Money money) {
        return BigDecimal.valueOf(money.hundredths())
                .multiply(zloty)
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact();
    }
}
