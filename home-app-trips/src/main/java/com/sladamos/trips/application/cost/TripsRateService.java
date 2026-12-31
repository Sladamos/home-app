package com.sladamos.trips.application.cost;

import com.sladamos.trips.domain.cost.CurrencyCode;
import com.sladamos.trips.domain.cost.ExchangeRate;
import com.sladamos.trips.domain.cost.ExchangeRates;
import org.springframework.stereotype.Service;

@Service
public class TripsRateService {

    private final ExchangeRates exchangeRates;

    public TripsRateService(ExchangeRates exchangeRates) {
        this.exchangeRates = exchangeRates;
    }

    public RateView rateOf(CurrencyCode currency) {
        ExchangeRate rate = currency.isZloty() ? ExchangeRate.ZLOTY : exchangeRates.today(currency);
        return new RateView(currency.value(), rate.zloty(), rate.on().orElse(null));
    }
}
