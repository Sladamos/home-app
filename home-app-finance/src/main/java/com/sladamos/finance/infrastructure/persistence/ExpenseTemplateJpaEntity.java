package com.sladamos.finance.infrastructure.persistence;

import com.sladamos.finance.domain.kind.ExpensePurpose;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity(name = "FinanceExpenseTemplate")
@Table(schema = "finance", name = "expense_template")
public class ExpenseTemplateJpaEntity {

    @Id
    private UUID id;

    @Column(name = "entry_number", insertable = false, updatable = false)
    private Long entryNumber;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "shop", nullable = false, length = 100)
    private String shop;

    @Column(name = "amount", nullable = false)
    private long amount;

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    @Column(name = "kind_id", nullable = false)
    private UUID kindId;

    @Enumerated(EnumType.STRING)
    @Column(name = "purpose", nullable = false, length = 10)
    private ExpensePurpose purpose;

    protected ExpenseTemplateJpaEntity() {}

    public ExpenseTemplateJpaEntity(UUID id) {
        this.id = id;
    }

    public UUID getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getShop() {
        return shop;
    }

    public void setShop(String shop) {
        this.shop = shop;
    }

    public long getAmount() {
        return amount;
    }

    public void setAmount(long amount) {
        this.amount = amount;
    }

    public UUID getAccountId() {
        return accountId;
    }

    public void setAccountId(UUID accountId) {
        this.accountId = accountId;
    }

    public UUID getKindId() {
        return kindId;
    }

    public void setKindId(UUID kindId) {
        this.kindId = kindId;
    }

    public ExpensePurpose getPurpose() {
        return purpose;
    }

    public void setPurpose(ExpensePurpose purpose) {
        this.purpose = purpose;
    }
}
