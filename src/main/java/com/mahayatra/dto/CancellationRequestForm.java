package com.mahayatra.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Validated form DTO for customer cancellation requests.
 */
public class CancellationRequestForm {

    @NotBlank(message = "Please provide a brief reason for cancellation")
    @Size(min = 5, max = 500, message = "Reason must be between 5 and 500 characters")
    private String reason;

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
