package com.sladamos.finance.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

@Entity(name = "FinancePhoneExpense")
@Table(schema = "finance", name = "phone_expense")
public class PhoneExpenseJpaEntity {

    @Id
    private UUID id;

    @Column(name = "entry_number", insertable = false, updatable = false)
    private Long entryNumber;

    @Column(name = "written_text", nullable = false, length = 300)
    private String writtenText;

    @Column(name = "written_on", nullable = false)
    private LocalDate writtenOn;

    protected PhoneExpenseJpaEntity() {}

    public UUID getId() {
        return id;
    }

    public String getWrittenText() {
        return writtenText;
    }

    public LocalDate getWrittenOn() {
        return writtenOn;
    }
}
