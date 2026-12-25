package com.mahayatra.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Validated form DTO for adding a traveler to a booking.
 * Traveler type (ADULT vs CHILD) is always derived server-side from age.
 */
public class BookingGuestForm {

    @NotBlank(message = "Traveler name is required")
    @Size(min = 2, max = 120, message = "Name must be between 2 and 120 characters")
    private String fullName;

    @Min(value = 1, message = "Age must be at least 1")
    @Max(value = 110, message = "Please enter a valid age")
    private int age = 18;

    @Size(max = 20)
    private String gender;

    @Size(max = 40)
    private String idProofType;

    @Pattern(regexp = "^$|^[A-Za-z0-9]{4}$", message = "Enter exactly the last 4 letters or digits (no full ID number)")
    private String idProofLast4;

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public int getAge() {
        return age;
    }

    public void setAge(int age) {
        this.age = age;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public String getIdProofType() {
        return idProofType;
    }

    public void setIdProofType(String idProofType) {
        this.idProofType = idProofType;
    }

    public String getIdProofLast4() {
        return idProofLast4;
    }

    public void setIdProofLast4(String idProofLast4) {
        this.idProofLast4 = idProofLast4;
    }
}
