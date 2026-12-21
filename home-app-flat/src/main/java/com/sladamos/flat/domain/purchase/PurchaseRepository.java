package com.sladamos.flat.domain.purchase;

public interface PurchaseRepository {

    Purchase current();

    void save(Purchase purchase);
}
