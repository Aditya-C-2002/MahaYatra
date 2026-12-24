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

import java.math.BigDecimal;

/**
 * Accommodation option linked to a specific destination.
 * Maps to the {@code hotel_options} table.
 */
@Entity
@Table(name = "hotel_options")
public class HotelOption {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "destination_id", nullable = false)
    private Destination destination;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "star_rating", nullable = false)
    private Byte starRating;

    @Column(name = "room_type", nullable = false, length = 100)
    private String roomType;

    @Column(name = "price_per_night_addon", nullable = false, precision = 10, scale = 2)
    private BigDecimal pricePerNightAddon = BigDecimal.ZERO;

    @Column(name = "is_demo_placeholder", nullable = false)
    private boolean demoPlaceholder = true;

    @Column(name = "notes", length = 300)
    private String notes;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    public HotelOption() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Destination getDestination() {
        return destination;
    }

    public void setDestination(Destination destination) {
        this.destination = destination;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Byte getStarRating() {
        return starRating;
    }

    public void setStarRating(Byte starRating) {
        this.starRating = starRating;
    }

    public String getRoomType() {
        return roomType;
    }

    public void setRoomType(String roomType) {
        this.roomType = roomType;
    }

    public BigDecimal getPricePerNightAddon() {
        return pricePerNightAddon;
    }

    public void setPricePerNightAddon(BigDecimal pricePerNightAddon) {
        this.pricePerNightAddon = pricePerNightAddon;
    }

    public boolean isDemoPlaceholder() {
        return demoPlaceholder;
    }

    public void setDemoPlaceholder(boolean demoPlaceholder) {
        this.demoPlaceholder = demoPlaceholder;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
