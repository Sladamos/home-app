package com.sladamos.organizer.infrastructure.persistence;

import com.sladamos.organizer.domain.task.PeriodUnit;
import com.sladamos.organizer.domain.task.RecurrenceKind;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

@Entity(name = "OrganizerTask")
@Table(schema = "organizer", name = "task")
public class TaskJpaEntity {

    @Id
    private UUID id;

    @Column(name = "entry_number", insertable = false, updatable = false)
    private Long entryNumber;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "description", nullable = false, length = 4000)
    private String description;

    @Column(name = "due_date")
    private LocalDate dueDate;

    @Column(name = "due_time")
    private LocalTime dueTime;

    @Enumerated(EnumType.STRING)
    @Column(name = "recurrence", nullable = false, length = 12)
    private RecurrenceKind recurrence;

    @Column(name = "every_count")
    private Integer everyCount;

    @Enumerated(EnumType.STRING)
    @Column(name = "every_unit", length = 6)
    private PeriodUnit everyUnit;

    @Column(name = "quiet_at_night", nullable = false)
    private boolean quietAtNight;

    @Column(name = "scheduled_on")
    private LocalDate scheduledOn;

    @Column(name = "fixed_day")
    private Integer fixedDay;

    @Column(name = "remind_before_count")
    private Integer remindBeforeCount;

    @Enumerated(EnumType.STRING)
    @Column(name = "remind_before_unit", length = 6)
    private PeriodUnit remindBeforeUnit;

    @Column(name = "remind_every_days")
    private Integer remindEveryDays;

    @Column(name = "remind_before_minutes")
    private Integer remindBeforeMinutes;

    @Column(name = "remind_every_minutes")
    private Integer remindEveryMinutes;

    @Column(name = "remind_important", nullable = false)
    private boolean remindImportant;

    @Column(name = "finished", nullable = false)
    private boolean finished;

    @Column(name = "trashed_on")
    private LocalDate trashedOn;

    protected TaskJpaEntity() {}

    public TaskJpaEntity(UUID id) {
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

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public LocalTime getDueTime() {
        return dueTime;
    }

    public void setDueTime(LocalTime dueTime) {
        this.dueTime = dueTime;
    }

    public RecurrenceKind getRecurrence() {
        return recurrence;
    }

    public void setRecurrence(RecurrenceKind recurrence) {
        this.recurrence = recurrence;
    }

    public Integer getEveryCount() {
        return everyCount;
    }

    public void setEveryCount(Integer everyCount) {
        this.everyCount = everyCount;
    }

    public PeriodUnit getEveryUnit() {
        return everyUnit;
    }

    public void setEveryUnit(PeriodUnit everyUnit) {
        this.everyUnit = everyUnit;
    }

    public boolean isRemindImportant() {
        return remindImportant;
    }

    public void setRemindImportant(boolean remindImportant) {
        this.remindImportant = remindImportant;
    }

    public boolean isQuietAtNight() {
        return quietAtNight;
    }

    public void setQuietAtNight(boolean quietAtNight) {
        this.quietAtNight = quietAtNight;
    }

    public LocalDate getScheduledOn() {
        return scheduledOn;
    }

    public void setScheduledOn(LocalDate scheduledOn) {
        this.scheduledOn = scheduledOn;
    }

    public Integer getFixedDay() {
        return fixedDay;
    }

    public void setFixedDay(Integer fixedDay) {
        this.fixedDay = fixedDay;
    }

    public Integer getRemindBeforeCount() {
        return remindBeforeCount;
    }

    public void setRemindBeforeCount(Integer remindBeforeCount) {
        this.remindBeforeCount = remindBeforeCount;
    }

    public PeriodUnit getRemindBeforeUnit() {
        return remindBeforeUnit;
    }

    public void setRemindBeforeUnit(PeriodUnit remindBeforeUnit) {
        this.remindBeforeUnit = remindBeforeUnit;
    }

    public Integer getRemindEveryDays() {
        return remindEveryDays;
    }

    public void setRemindEveryDays(Integer remindEveryDays) {
        this.remindEveryDays = remindEveryDays;
    }

    public boolean isFinished() {
        return finished;
    }

    public void setFinished(boolean finished) {
        this.finished = finished;
    }

    public LocalDate getTrashedOn() {
        return trashedOn;
    }

    public void setTrashedOn(LocalDate trashedOn) {
        this.trashedOn = trashedOn;
    }

    public Integer getRemindBeforeMinutes() {
        return remindBeforeMinutes;
    }

    public void setRemindBeforeMinutes(Integer remindBeforeMinutes) {
        this.remindBeforeMinutes = remindBeforeMinutes;
    }

    public Integer getRemindEveryMinutes() {
        return remindEveryMinutes;
    }

    public void setRemindEveryMinutes(Integer remindEveryMinutes) {
        this.remindEveryMinutes = remindEveryMinutes;
    }
}
