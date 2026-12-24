package com.mahayatra.repository;

import com.mahayatra.entity.Booking;
import com.mahayatra.enums.BookingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    Optional<Booking> findByBookingReference(String bookingReference);

    // Enforces ownership at the query level to prevent customers from reading other users' bookings
    Optional<Booking> findByBookingReferenceAndUserId(String bookingReference, Long userId);

    Page<Booking> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    Page<Booking> findByAssignedAgentIdOrderByCreatedAtDesc(Long agentId, Pageable pageable);

    Page<Booking> findByBookingStatusOrderByCreatedAtDesc(BookingStatus status, Pageable pageable);

    long countByBookingStatus(BookingStatus status);
}
