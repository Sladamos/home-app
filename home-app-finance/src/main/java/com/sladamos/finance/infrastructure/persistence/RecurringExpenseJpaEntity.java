package com.sladamos.finance.infrastructure.persistence;

import com.sladamos.finance.domain.kind.ExpensePurpose;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

@Entity(name = "FinanceRecurringExpense")
@Table(schema = "finance", name = "recurring_expense")
public class RecurringExpenseJpaEntity {

    @Id
    private UUID id;

    @Column(name = "entry_number", insertable = false, updatable = false)
    private Long entryNumber;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "amount", nullable = false)
    private long amount;

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    @Column(name = "kind_id", nullable = false)
    private UUID kindId;

    @Enumerated(EnumType.STRING)
    @Column(name = "purpose", nullable = false, length = 10)
    private ExpensePurpose purpose;

    @Column(name = "first_date", nullable = false)
    private LocalDate firstDate;

    @Column(name = "booked_months", nullable = false)
    private int bookedMonths;

    protected RecurringExpenseJpaEntity() {}

    public RecurringExpenseJpaEntity(UUID id) {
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

    public LocalDate getFirstDate() {
        return firstDate;
    }

    public void setFirstDate(LocalDate firstDate) {
        this.firstDate = firstDate;
    }

    public int getBookedMonths() {
        return bookedMonths;
    }

    public void setBookedMonths(int bookedMonths) {
        this.bookedMonths = bookedMonths;
    }
}
