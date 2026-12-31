package com.sladamos.trips.domain.cost;

public interface ExchangeRates {

    ExchangeRate today(CurrencyCode currency);
}
