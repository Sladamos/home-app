package com.sladamos.finance.infrastructure.persistence;

import com.sladamos.finance.domain.operation.IncomeSource;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity(name = "FinanceRecurringIncome")
@Table(schema = "finance", name = "recurring_income")
public class RecurringIncomeJpaEntity {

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

    @Enumerated(EnumType.STRING)
    @Column(name = "source", nullable = false, length = 10)
    private IncomeSource source;

    @Column(name = "first_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "day_of_month", nullable = false)
    private int dayOfMonth;

    @Column(name = "next_date", nullable = false)
    private LocalDate nextDate;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            schema = "finance",
            name = "recurring_income_step",
            joinColumns = @JoinColumn(name = "recurring_income_id", nullable = false))
    @OrderColumn(name = "place", nullable = false)
    private List<IncomeStepJpaValue> steps = new ArrayList<>();

    protected RecurringIncomeJpaEntity() {}

    public RecurringIncomeJpaEntity(UUID id) {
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

    public IncomeSource getSource() {
        return source;
    }

    public void setSource(IncomeSource source) {
        this.source = source;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public int getDayOfMonth() {
        return dayOfMonth;
    }

    public void setDayOfMonth(int dayOfMonth) {
        this.dayOfMonth = dayOfMonth;
    }

    public LocalDate getNextDate() {
        return nextDate;
    }

    public void setNextDate(LocalDate nextDate) {
        this.nextDate = nextDate;
    }

    public List<IncomeStepJpaValue> getSteps() {
        return steps;
    }

    public void setSteps(List<IncomeStepJpaValue> steps) {
        this.steps.clear();
        this.steps.addAll(steps);
    }
}
