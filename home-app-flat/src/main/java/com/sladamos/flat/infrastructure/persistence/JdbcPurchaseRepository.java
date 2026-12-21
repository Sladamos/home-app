package com.sladamos.flat.infrastructure.persistence;

import com.sladamos.flat.domain.purchase.Purchase;
import com.sladamos.flat.domain.purchase.PurchaseCredit;
import com.sladamos.flat.domain.purchase.PurchaseRepository;
import com.sladamos.flat.domain.purchase.PurchaseSavings;
import com.sladamos.flat.domain.purchase.PurchaseStep;
import java.math.BigDecimal;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcPurchaseRepository implements PurchaseRepository {

    private final JdbcClient jdbcClient;

    public JdbcPurchaseRepository(@Qualifier("flatJdbcClient") JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public Purchase current() {
        Set<PurchaseStep> doneSteps =
                jdbcClient.sql("SELECT step FROM flat.purchase_step").query(String.class).list().stream()
                        .map(PurchaseStep::valueOf)
                        .collect(Collectors.toSet());
        return jdbcClient
                .sql("SELECT * FROM flat.purchase")
                .query((row, position) -> {
                    PurchaseSavings savings = new PurchaseSavings(
                            row.getInt("contribution"), row.getInt("saved"), row.getInt("monthly_saving"));
                    BigDecimal interest = row.getBigDecimal("interest");
                    PurchaseCredit credit = new PurchaseCredit(interest, row.getInt("years"));
                    BigDecimal extraCosts = row.getBigDecimal("extra_costs");
                    return new Purchase(row.getInt("price"), savings, credit, extraCosts, doneSteps);
                })
                .single();
    }

    @Override
    public void save(Purchase purchase) {
        PurchaseSavings savings = purchase.savings();
        PurchaseCredit credit = purchase.credit();
        jdbcClient
                .sql("UPDATE flat.purchase SET price = :price, contribution = :contribution, saved = :saved,"
                        + " monthly_saving = :monthly, interest = :interest, years = :years, extra_costs = :extra")
                .param("price", purchase.price())
                .param("contribution", savings.contribution())
                .param("saved", savings.saved())
                .param("monthly", savings.monthly())
                .param("interest", credit.interest())
                .param("years", credit.years())
                .param("extra", purchase.extraCosts())
                .update();
        jdbcClient.sql("DELETE FROM flat.purchase_step").update();
        purchase.doneSteps().forEach(this::saveStep);
    }

    private void saveStep(PurchaseStep step) {
        jdbcClient
                .sql("INSERT INTO flat.purchase_step (step) VALUES (:step)")
                .param("step", step.name())
                .update();
    }
}
