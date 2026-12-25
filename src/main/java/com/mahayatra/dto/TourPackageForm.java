package com.mahayatra.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Validated DTO for creating or editing a tour package from the Agent/Admin portals.
 */
public class TourPackageForm {

    @NotBlank(message = "Package title is required")
    @Size(max = 180)
    private String title;

    @NotBlank(message = "Slug is required")
    @Pattern(regexp = "^[a-z0-9]+(?:-[a-z0-9]+)*$", message = "Use lowercase letters, numbers, and hyphens only")
    @Size(max = 200)
    private String slug;

    @NotBlank(message = "Departure city is required")
    @Size(max = 80)
    private String departureCity;

    @Min(value = 1, message = "Duration must be at least 1 day")
    private int durationDays = 1;

    @Min(value = 0, message = "Nights cannot be negative")
    private int durationNights = 0;

    @NotNull(message = "Original price is required")
    @DecimalMin(value = "0.01", message = "Original price must be greater than zero")
    private BigDecimal originalPrice;

    @NotNull(message = "Selling price is required")
    @DecimalMin(value = "0.01", message = "Selling price must be greater than zero")
    private BigDecimal sellingPrice;

    @NotNull(message = "Child price is required")
    @DecimalMin(value = "0.00", message = "Child price cannot be negative")
    private BigDecimal childPrice;

    @NotBlank(message = "Summary is required")
    @Size(max = 400)
    private String summary;

    private String description;
    private String inclusions;
    private String exclusions;
    private String coverImageUrl = "/images/img-1.jpg";
    private boolean featured;
    private boolean dataVerified;
    private boolean active = true;

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public String getDepartureCity() { return departureCity; }
    public void setDepartureCity(String departureCity) { this.departureCity = departureCity; }
    public int getDurationDays() { return durationDays; }
    public void setDurationDays(int durationDays) { this.durationDays = durationDays; }
    public int getDurationNights() { return durationNights; }
    public void setDurationNights(int durationNights) { this.durationNights = durationNights; }
    public BigDecimal getOriginalPrice() { return originalPrice; }
    public void setOriginalPrice(BigDecimal originalPrice) { this.originalPrice = originalPrice; }
    public BigDecimal getSellingPrice() { return sellingPrice; }
    public void setSellingPrice(BigDecimal sellingPrice) { this.sellingPrice = sellingPrice; }
    public BigDecimal getChildPrice() { return childPrice; }
    public void setChildPrice(BigDecimal childPrice) { this.childPrice = childPrice; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getInclusions() { return inclusions; }
    public void setInclusions(String inclusions) { this.inclusions = inclusions; }
    public String getExclusions() { return exclusions; }
    public void setExclusions(String exclusions) { this.exclusions = exclusions; }
    public String getCoverImageUrl() { return coverImageUrl; }
    public void setCoverImageUrl(String coverImageUrl) { this.coverImageUrl = coverImageUrl; }
    public boolean isFeatured() { return featured; }
    public void setFeatured(boolean featured) { this.featured = featured; }
    public boolean isDataVerified() { return dataVerified; }
    public void setDataVerified(boolean dataVerified) { this.dataVerified = dataVerified; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
