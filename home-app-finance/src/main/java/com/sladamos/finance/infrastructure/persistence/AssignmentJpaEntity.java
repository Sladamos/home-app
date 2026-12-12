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

@Entity(name = "FinanceAssignment")
@Table(schema = "finance", name = "assignment")
public class AssignmentJpaEntity {

    @Id
    private UUID id;

    @Column(name = "entry_number", insertable = false, updatable = false)
    private Long entryNumber;

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    @Enumerated(EnumType.STRING)
    @Column(name = "purpose", nullable = false, length = 10)
    private ExpensePurpose purpose;

    @Column(name = "amount", nullable = false)
    private long amount;

    @Column(name = "assignment_date", nullable = false)
    private LocalDate date;

    protected AssignmentJpaEntity() {}

    public AssignmentJpaEntity(UUID id) {
        this.id = id;
    }

    public UUID getId() {
        return id;
    }

    public UUID getAccountId() {
        return accountId;
    }

    public void setAccountId(UUID accountId) {
        this.accountId = accountId;
    }

    public ExpensePurpose getPurpose() {
        return purpose;
    }

    public void setPurpose(ExpensePurpose purpose) {
        this.purpose = purpose;
    }

    public long getAmount() {
        return amount;
    }

    public void setAmount(long amount) {
        this.amount = amount;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }
}
