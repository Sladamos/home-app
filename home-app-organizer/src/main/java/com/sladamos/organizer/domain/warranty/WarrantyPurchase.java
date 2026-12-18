package com.sladamos.organizer.domain.warranty;

import com.sladamos.organizer.domain.exception.InvalidOrganizerValueException;
import java.time.LocalDate;
import java.util.Optional;

public record WarrantyPurchase(String shop, Optional<LocalDate> boughtOn) {

    public static final int MAX_SHOP_LENGTH = 200;

    public WarrantyPurchase {
        shop = shop == null ? "" : shop.strip();
        if (boughtOn == null || shop.length() > MAX_SHOP_LENGTH) {
            throw new InvalidOrganizerValueException("organizer.validation.shop");
        }
    }
}
