package com.mahayatra.enums;

/**
 * States for a payment attempt linked to a booking.
 */
public enum PaymentStatus {
    INITIATED,
    PENDING,
    SUCCESS,
    FAILED,
    REFUNDED
}
