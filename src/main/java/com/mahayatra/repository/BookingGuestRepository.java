package com.mahayatra.repository;

import com.mahayatra.entity.BookingGuest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BookingGuestRepository extends JpaRepository<BookingGuest, Long> {

    List<BookingGuest> findByBookingIdOrderByIdAsc(Long bookingId);
}
