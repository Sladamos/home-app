package com.sladamos.sport.infrastructure.persistence;

import com.sladamos.sport.domain.sailing.CrewRole;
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

@Entity(name = "SportCruise")
@Table(schema = "sport", name = "cruise")
public class CruiseJpaEntity {

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "entry_number", insertable = false, updatable = false)
    private Long entryNumber;

    @Column(name = "name")
    private String name;

    @Column(name = "starts_on")
    private LocalDate startsOn;

    @Column(name = "ends_on")
    private LocalDate endsOn;

    @Column(name = "yacht")
    private String yacht;

    @Enumerated(EnumType.STRING)
    @Column(name = "crew_role")
    private CrewRole role;

    @Column(name = "skipper")
    private String skipper;

    @Column(name = "crew")
    private String crew;

    @Column(name = "sailing_hours")
    private Integer hours;

    @Column(name = "night_hours")
    private Integer nightHours;

    @Column(name = "trashed_on")
    private LocalDate trashedOn;

    @ElementCollection
    @CollectionTable(
            schema = "sport",
            name = "cruise_waypoint",
            joinColumns = @JoinColumn(name = "cruise_id", nullable = false))
    @OrderColumn(name = "place", nullable = false)
    private List<CruiseWaypointJpaValue> waypoints = new ArrayList<>();

    @ElementCollection
    @CollectionTable(
            schema = "sport",
            name = "logbook_entry",
            joinColumns = @JoinColumn(name = "cruise_id", nullable = false))
    private List<LogbookEntryJpaValue> logbook = new ArrayList<>();

    protected CruiseJpaEntity() {}

    public CruiseJpaEntity(UUID id) {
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

    public LocalDate getStartsOn() {
        return startsOn;
    }

    public void setStartsOn(LocalDate startsOn) {
        this.startsOn = startsOn;
    }

    public LocalDate getEndsOn() {
        return endsOn;
    }

    public void setEndsOn(LocalDate endsOn) {
        this.endsOn = endsOn;
    }

    public String getYacht() {
        return yacht;
    }

    public void setYacht(String yacht) {
        this.yacht = yacht;
    }

    public CrewRole getRole() {
        return role;
    }

    public void setRole(CrewRole role) {
        this.role = role;
    }

    public String getSkipper() {
        return skipper;
    }

    public void setSkipper(String skipper) {
        this.skipper = skipper;
    }

    public String getCrew() {
        return crew;
    }

    public void setCrew(String crew) {
        this.crew = crew;
    }

    public Integer getHours() {
        return hours;
    }

    public void setHours(Integer hours) {
        this.hours = hours;
    }

    public Integer getNightHours() {
        return nightHours;
    }

    public void setNightHours(Integer nightHours) {
        this.nightHours = nightHours;
    }

    public LocalDate getTrashedOn() {
        return trashedOn;
    }

    public void setTrashedOn(LocalDate trashedOn) {
        this.trashedOn = trashedOn;
    }

    public List<CruiseWaypointJpaValue> getWaypoints() {
        return waypoints;
    }

    public void setWaypoints(List<CruiseWaypointJpaValue> waypoints) {
        this.waypoints.clear();
        this.waypoints.addAll(waypoints);
    }

    public List<LogbookEntryJpaValue> getLogbook() {
        return logbook;
    }

    public void setLogbook(List<LogbookEntryJpaValue> logbook) {
        this.logbook.clear();
        this.logbook.addAll(logbook);
    }
}
