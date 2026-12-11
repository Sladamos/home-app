package com.sladamos.finance.infrastructure.persistence;

import com.sladamos.finance.domain.kind.ExpensePurpose;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity(name = "FinanceExpenseKind")
@Table(schema = "finance", name = "expense_kind")
public class ExpenseKindJpaEntity {

    @Id
    private UUID id;

    @Column(name = "name", nullable = false, length = 60)
    private String name;

    @Column(name = "name_key", nullable = false, length = 60)
    private String nameKey;

    @Column(name = "icon", nullable = false, length = 200_000)
    private String icon;

    @Enumerated(EnumType.STRING)
    @Column(name = "purpose", nullable = false, length = 10)
    private ExpensePurpose purpose;

    @Column(name = "archived", nullable = false)
    private boolean archived;

    @Column(name = "place", nullable = false)
    private int place;

    protected ExpenseKindJpaEntity() {}

    public ExpenseKindJpaEntity(UUID id, int place) {
        this.id = id;
        this.place = place;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setNameKey(String nameKey) {
        this.nameKey = nameKey;
    }

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }

    public ExpensePurpose getPurpose() {
        return purpose;
    }

    public void setPurpose(ExpensePurpose purpose) {
        this.purpose = purpose;
    }

    public boolean isArchived() {
        return archived;
    }

    public void setArchived(boolean archived) {
        this.archived = archived;
    }

    public int getPlace() {
        return place;
    }
}
