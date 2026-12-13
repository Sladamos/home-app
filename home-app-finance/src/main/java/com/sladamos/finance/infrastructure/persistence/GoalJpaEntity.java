package com.sladamos.finance.infrastructure.persistence;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity(name = "FinanceGoal")
@Table(schema = "finance", name = "goal")
public class GoalJpaEntity {

    @Id
    private UUID id;

    @Column(name = "entry_number", insertable = false, updatable = false)
    private Long entryNumber;

    @Column(name = "name", nullable = false, length = 60)
    private String name;

    @Column(name = "target", nullable = false)
    private long target;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "deadline")
    private LocalDate deadline;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            schema = "finance",
            name = "goal_entry",
            joinColumns = @JoinColumn(name = "goal_id", nullable = false))
    @OrderColumn(name = "place", nullable = false)
    private List<GoalEntryJpaValue> entries = new ArrayList<>();

    protected GoalJpaEntity() {}

    public GoalJpaEntity(UUID id) {
        this.id = id;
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

    public long getTarget() {
        return target;
    }

    public void setTarget(long target) {
        this.target = target;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getDeadline() {
        return deadline;
    }

    public void setDeadline(LocalDate deadline) {
        this.deadline = deadline;
    }

    public List<GoalEntryJpaValue> getEntries() {
        return entries;
    }

    public void changeEntries(List<GoalEntryJpaValue> newEntries) {
        entries.clear();
        entries.addAll(newEntries);
    }
}
