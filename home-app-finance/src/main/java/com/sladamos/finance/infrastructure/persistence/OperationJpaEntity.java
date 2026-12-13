package com.sladamos.finance.infrastructure.persistence;

import com.sladamos.finance.domain.operation.IncomePurpose;
import com.sladamos.finance.domain.operation.IncomeSource;
import com.sladamos.finance.domain.operation.OperationType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity(name = "FinanceOperation")
@Table(schema = "finance", name = "operation")
public class OperationJpaEntity {

    @Id
    private UUID id;

    @Column(name = "entry_number", insertable = false, updatable = false)
    private Long entryNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 10)
    private OperationType type;

    @Column(name = "operation_date", nullable = false)
    private LocalDate date;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "description", nullable = false, length = 2000)
    private String description;

    @Column(name = "amount", nullable = false)
    private long amount;

    @Column(name = "from_account_id")
    private UUID fromAccountId;

    @Column(name = "to_account_id")
    private UUID toAccountId;

    @Enumerated(EnumType.STRING)
    @Column(name = "income_source", length = 10)
    private IncomeSource incomeSource;

    @Enumerated(EnumType.STRING)
    @Column(name = "income_purpose", length = 10)
    private IncomePurpose incomePurpose;

    @Column(name = "shop", length = 100)
    private String shop;

    @Column(name = "unexpected", nullable = false)
    private boolean unexpected;

    @Column(name = "big", nullable = false)
    private boolean big;

    @Column(name = "person", length = 60)
    private String person;

    @Column(name = "due_date")
    private LocalDate dueDate;

    @Column(name = "debt_id")
    private UUID debtId;

    @Column(name = "refunded_id")
    private UUID refundedId;

    @ElementCollection
    @CollectionTable(
            schema = "finance",
            name = "expense_part",
            joinColumns = @JoinColumn(name = "operation_id", nullable = false))
    @OrderColumn(name = "place", nullable = false)
    private List<ExpensePartJpaValue> parts = new ArrayList<>();

    protected OperationJpaEntity() {}

    public OperationJpaEntity(UUID id) {
        this.id = id;
    }

    public UUID getId() {
        return id;
    }

    public Long getEntryNumber() {
        return entryNumber;
    }

    public OperationType getType() {
        return type;
    }

    public void setType(OperationType type) {
        this.type = type;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public long getAmount() {
        return amount;
    }

    public void setAmount(long amount) {
        this.amount = amount;
    }

    public UUID getFromAccountId() {
        return fromAccountId;
    }

    public void setFromAccountId(UUID fromAccountId) {
        this.fromAccountId = fromAccountId;
    }

    public UUID getToAccountId() {
        return toAccountId;
    }

    public void setToAccountId(UUID toAccountId) {
        this.toAccountId = toAccountId;
    }

    public IncomeSource getIncomeSource() {
        return incomeSource;
    }

    public void setIncomeSource(IncomeSource incomeSource) {
        this.incomeSource = incomeSource;
    }

    public IncomePurpose getIncomePurpose() {
        return incomePurpose;
    }

    public void setIncomePurpose(IncomePurpose incomePurpose) {
        this.incomePurpose = incomePurpose;
    }

    public String getShop() {
        return shop;
    }

    public void setShop(String shop) {
        this.shop = shop;
    }

    public boolean isUnexpected() {
        return unexpected;
    }

    public void setUnexpected(boolean unexpected) {
        this.unexpected = unexpected;
    }

    public boolean isBig() {
        return big;
    }

    public void setBig(boolean big) {
        this.big = big;
    }

    public String getPerson() {
        return person;
    }

    public void setPerson(String person) {
        this.person = person;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public UUID getDebtId() {
        return debtId;
    }

    public void setDebtId(UUID debtId) {
        this.debtId = debtId;
    }

    public UUID getRefundedId() {
        return refundedId;
    }

    public void setRefundedId(UUID refundedId) {
        this.refundedId = refundedId;
    }

    public List<ExpensePartJpaValue> getParts() {
        return parts;
    }

    public void changeParts(List<ExpensePartJpaValue> newParts) {
        parts.clear();
        parts.addAll(newParts);
    }
}
