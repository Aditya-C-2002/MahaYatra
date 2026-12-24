package com.mahayatra.enums;

/**
 * Lifecycle states of a customer tour booking.
 */
public enum BookingStatus {
    PENDING_PAYMENT,
    CONFIRMED,
    IN_PROGRESS,
    COMPLETED,
    CANCELLATION_REQUESTED,
    CANCELLED,
    REJECTED
}
