package com.sladamos.organizer.infrastructure.persistence;

import com.sladamos.organizer.domain.task.PeriodUnit;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

@Entity(name = "OrganizerWarranty")
@Table(schema = "organizer", name = "warranty")
public class WarrantyJpaEntity {

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "entry_number", insertable = false, updatable = false)
    private Long entryNumber;

    @Column(name = "name")
    private String name;

    @Column(name = "shop")
    private String shop;

    @Column(name = "description")
    private String description;

    @Column(name = "bought_on")
    private LocalDate boughtOn;

    @Column(name = "valid_until")
    private LocalDate validUntil;

    @Column(name = "remind_before_count")
    private Integer remindBeforeCount;

    @Enumerated(EnumType.STRING)
    @Column(name = "remind_before_unit")
    private PeriodUnit remindBeforeUnit;

    @Column(name = "equipment_id")
    private UUID equipmentId;

    @Column(name = "trashed_on")
    private LocalDate trashedOn;

    protected WarrantyJpaEntity() {}

    public WarrantyJpaEntity(UUID id) {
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

    public String getShop() {
        return shop;
    }

    public void setShop(String shop) {
        this.shop = shop;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDate getBoughtOn() {
        return boughtOn;
    }

    public void setBoughtOn(LocalDate boughtOn) {
        this.boughtOn = boughtOn;
    }

    public LocalDate getValidUntil() {
        return validUntil;
    }

    public void setValidUntil(LocalDate validUntil) {
        this.validUntil = validUntil;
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

    public UUID getEquipmentId() {
        return equipmentId;
    }

    public void setEquipmentId(UUID equipmentId) {
        this.equipmentId = equipmentId;
    }

    public LocalDate getTrashedOn() {
        return trashedOn;
    }

    public void setTrashedOn(LocalDate trashedOn) {
        this.trashedOn = trashedOn;
    }
}
