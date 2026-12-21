package com.sladamos.flat.application.preference;

import com.sladamos.flat.application.FlatTransactional;
import com.sladamos.flat.domain.purchase.Purchase;
import com.sladamos.flat.domain.purchase.PurchaseCredit;
import com.sladamos.flat.domain.purchase.PurchaseRepository;
import com.sladamos.flat.domain.purchase.PurchaseSavings;
import com.sladamos.flat.domain.purchase.PurchaseStep;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
@FlatTransactional
public class FlatPurchaseService {

    private final PurchaseRepository purchaseRepository;

    public FlatPurchaseService(PurchaseRepository purchaseRepository) {
        this.purchaseRepository = purchaseRepository;
    }

    @FlatTransactional(readOnly = true)
    public FlatPurchaseView current() {
        Purchase purchase = purchaseRepository.current();
        PurchaseSavings savings = purchase.savings();
        PurchaseCredit credit = purchase.credit();
        List<PurchaseStep> doneSteps = purchase.doneSteps().stream().sorted().toList();
        return new FlatPurchaseView(
                purchase.price(),
                savings.contribution(),
                savings.saved(),
                savings.monthly(),
                credit.interest(),
                credit.years(),
                purchase.extraCosts(),
                doneSteps);
    }

    public void put(Purchase purchase) {
        purchaseRepository.save(purchase);
    }
}
