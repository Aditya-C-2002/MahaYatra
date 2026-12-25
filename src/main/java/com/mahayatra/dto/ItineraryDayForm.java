package com.mahayatra.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Validated DTO for adding a day-wise itinerary entry to a package.
 */
public class ItineraryDayForm {

    @Min(value = 1, message = "Day number must be at least 1")
    private int dayNumber = 1;

    @NotBlank(message = "Day title is required")
    @Size(max = 200)
    private String title;

    @NotBlank(message = "Description is required")
    private String description;

    @Size(max = 100)
    private String mealsIncluded;

    @Size(max = 100)
    private String overnightCity;

    public int getDayNumber() { return dayNumber; }
    public void setDayNumber(int dayNumber) { this.dayNumber = dayNumber; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getMealsIncluded() { return mealsIncluded; }
    public void setMealsIncluded(String mealsIncluded) { this.mealsIncluded = mealsIncluded; }
    public String getOvernightCity() { return overnightCity; }
    public void setOvernightCity(String overnightCity) { this.overnightCity = overnightCity; }
}
