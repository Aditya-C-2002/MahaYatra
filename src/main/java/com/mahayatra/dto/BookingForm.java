package com.mahayatra.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * Validated form DTO for creating a new customer tour booking.
 * Monetary totals are intentionally excluded and always computed server-side.
 */
public class BookingForm {

    @NotBlank(message = "Package selection is required")
    private String packageSlug;

    @NotNull(message = "Please select a travel start date")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate travelStartDate;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate travelEndDate;

    @Min(value = 1, message = "At least 1 adult traveler is required")
    @Max(value = 20, message = "Maximum 20 adults per booking")
    private int adultCount = 1;

    @Min(value = 0, message = "Child count cannot be negative")
    @Max(value = 20, message = "Maximum 20 children per booking")
    private int childCount = 0;

    private Long hotelOptionId;

    @Size(max = 50, message = "Vehicle preference must be 50 characters or fewer")
    private String vehiclePreference;

    @Size(max = 500, message = "Special requests must be 500 characters or fewer")
    private String specialRequests;

    public String getPackageSlug() {
        return packageSlug;
    }

    public void setPackageSlug(String packageSlug) {
        this.packageSlug = packageSlug;
    }

    public LocalDate getTravelStartDate() {
        return travelStartDate;
    }

    public void setTravelStartDate(LocalDate travelStartDate) {
        this.travelStartDate = travelStartDate;
    }

    public LocalDate getTravelEndDate() {
        return travelEndDate;
    }

    public void setTravelEndDate(LocalDate travelEndDate) {
        this.travelEndDate = travelEndDate;
    }

    public int getAdultCount() {
        return adultCount;
    }

    public void setAdultCount(int adultCount) {
        this.adultCount = adultCount;
    }

    public int getChildCount() {
        return childCount;
    }

    public void setChildCount(int childCount) {
        this.childCount = childCount;
    }

    public Long getHotelOptionId() {
        return hotelOptionId;
    }

    public void setHotelOptionId(Long hotelOptionId) {
        this.hotelOptionId = hotelOptionId;
    }

    public String getVehiclePreference() {
        return vehiclePreference;
    }

    public void setVehiclePreference(String vehiclePreference) {
        this.vehiclePreference = vehiclePreference;
    }

    public String getSpecialRequests() {
        return specialRequests;
    }

    public void setSpecialRequests(String specialRequests) {
        this.specialRequests = specialRequests;
    }
}
