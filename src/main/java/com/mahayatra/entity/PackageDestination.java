package com.mahayatra.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Join entity linking a {@link TourPackage} to a {@link Destination} with ordering and stay nights.
 * Maps to the {@code package_destinations} table.
 */
@Entity
@Table(
        name = "package_destinations",
        uniqueConstraints = @UniqueConstraint(name = "uk_pkg_dest", columnNames = {"package_id", "destination_id"})
)
public class PackageDestination {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "package_id", nullable = false)
    private TourPackage tourPackage;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "destination_id", nullable = false)
    private Destination destination;

    @Column(name = "visit_order", nullable = false)
    private int visitOrder = 1;

    @Column(name = "nights_stay", nullable = false)
    private int nightsStay = 0;

    public PackageDestination() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public TourPackage getTourPackage() {
        return tourPackage;
    }

    public void setTourPackage(TourPackage tourPackage) {
        this.tourPackage = tourPackage;
    }

    public Destination getDestination() {
        return destination;
    }

    public void setDestination(Destination destination) {
        this.destination = destination;
    }

    public int getVisitOrder() {
        return visitOrder;
    }

    public void setVisitOrder(int visitOrder) {
        this.visitOrder = visitOrder;
    }

    public int getNightsStay() {
        return nightsStay;
    }

    public void setNightsStay(int nightsStay) {
        this.nightsStay = nightsStay;
    }
}
