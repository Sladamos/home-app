package com.sladamos.flat.api;

import com.sladamos.flat.api.request.PutFlatPurchaseRequest;
import com.sladamos.flat.api.request.PutFlatRequirementRequest;
import com.sladamos.flat.domain.exception.InvalidFlatValueException;
import com.sladamos.flat.domain.purchase.Purchase;
import com.sladamos.flat.domain.purchase.PurchaseCredit;
import com.sladamos.flat.domain.purchase.PurchaseSavings;
import com.sladamos.flat.domain.requirement.Criterion;
import com.sladamos.flat.domain.requirement.Requirement;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class FlatPreferencesRequestMapper {

    public Requirement requirement(Criterion criterion, PutFlatRequirementRequest request) {
        return new Requirement(
                criterion, request.weight(), request.required(), Optional.ofNullable(request.limit()));
    }

    public Purchase purchase(PutFlatPurchaseRequest request) {
        if (request.interest() == null || request.extraCosts() == null || request.doneSteps() == null) {
            throw new InvalidFlatValueException("flat.validation.purchase");
        }
        PurchaseSavings savings =
                new PurchaseSavings(request.contribution(), request.saved(), request.monthlySaving());
        PurchaseCredit credit = new PurchaseCredit(request.interest(), request.years());
        return new Purchase(request.price(), savings, credit, request.extraCosts(), request.doneSteps());
    }
}
