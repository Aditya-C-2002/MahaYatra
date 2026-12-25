package com.mahayatra.dto;

import com.mahayatra.enums.DestinationCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Validated DTO for creating or editing a destination.
 */
public class DestinationForm {

    @NotBlank(message = "Destination name is required")
    @Size(max = 120)
    private String name;

    @NotBlank(message = "Slug is required")
    @Pattern(regexp = "^[a-z0-9]+(?:-[a-z0-9]+)*$", message = "Use lowercase letters, numbers, and hyphens only")
    @Size(max = 140)
    private String slug;

    @NotBlank(message = "District is required")
    @Size(max = 80)
    private String district;

    @Size(max = 80)
    private String region;

    @NotNull(message = "Category is required")
    private DestinationCategory category;

    @NotBlank(message = "Short description is required")
    @Size(max = 300)
    private String shortDescription;

    private String description;
    private String bestSeason;
    private String imageUrl = "/images/img-2.jpg";

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public String getDistrict() { return district; }
    public void setDistrict(String district) { this.district = district; }
    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }
    public DestinationCategory getCategory() { return category; }
    public void setCategory(DestinationCategory category) { this.category = category; }
    public String getShortDescription() { return shortDescription; }
    public void setShortDescription(String shortDescription) { this.shortDescription = shortDescription; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getBestSeason() { return bestSeason; }
    public void setBestSeason(String bestSeason) { this.bestSeason = bestSeason; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
}
