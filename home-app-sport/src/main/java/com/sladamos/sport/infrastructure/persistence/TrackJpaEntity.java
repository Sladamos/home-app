package com.sladamos.sport.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

@Entity(name = "SportTrack")
@Table(schema = "sport", name = "track")
public class TrackJpaEntity {

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "stored_on")
    private LocalDate storedOn;

    @Column(name = "distance_metres")
    private int distanceMetres;

    @Column(name = "climb_metres")
    private int climbMetres;

    @Column(name = "descent_metres")
    private int descentMetres;

    @Column(name = "highest_metres")
    private Integer highestMetres;

    @Column(name = "south")
    private double south;

    @Column(name = "west")
    private double west;

    @Column(name = "north")
    private double north;

    @Column(name = "east")
    private double east;

    protected TrackJpaEntity() {}

    public TrackJpaEntity(UUID id) {
        this.id = id;
    }

    public UUID getId() {
        return id;
    }

    public LocalDate getStoredOn() {
        return storedOn;
    }

    public void setStoredOn(LocalDate storedOn) {
        this.storedOn = storedOn;
    }

    public int getDistanceMetres() {
        return distanceMetres;
    }

    public void setDistanceMetres(int distanceMetres) {
        this.distanceMetres = distanceMetres;
    }

    public int getClimbMetres() {
        return climbMetres;
    }

    public void setClimbMetres(int climbMetres) {
        this.climbMetres = climbMetres;
    }

    public int getDescentMetres() {
        return descentMetres;
    }

    public void setDescentMetres(int descentMetres) {
        this.descentMetres = descentMetres;
    }

    public Integer getHighestMetres() {
        return highestMetres;
    }

    public void setHighestMetres(Integer highestMetres) {
        this.highestMetres = highestMetres;
    }

    public double getSouth() {
        return south;
    }

    public void setSouth(double south) {
        this.south = south;
    }

    public double getWest() {
        return west;
    }

    public void setWest(double west) {
        this.west = west;
    }

    public double getNorth() {
        return north;
    }

    public void setNorth(double north) {
        this.north = north;
    }

    public double getEast() {
        return east;
    }

    public void setEast(double east) {
        this.east = east;
    }
}
