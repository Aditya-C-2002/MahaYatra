package com.mahayatra.repository;

import com.mahayatra.entity.Booking;
import com.mahayatra.enums.BookingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    Optional<Booking> findByBookingReference(String bookingReference);

    // Enforces ownership at the query level to prevent customers from reading other users' bookings
    Optional<Booking> findByBookingReferenceAndUserId(String bookingReference, Long userId);

    @Query("SELECT b FROM Booking b " +
           "JOIN FETCH b.tourPackage " +
           "JOIN FETCH b.user " +
           "LEFT JOIN FETCH b.hotelOption " +
           "WHERE b.bookingReference = :ref AND b.user.id = :userId")
    Optional<Booking> findCustomerBookingWithDetails(@Param("ref") String bookingReference, @Param("userId") Long userId);

    @Query(value = "SELECT b FROM Booking b JOIN FETCH b.tourPackage WHERE b.user.id = :userId ORDER BY b.createdAt DESC",
           countQuery = "SELECT COUNT(b) FROM Booking b WHERE b.user.id = :userId")
    Page<Booking> findByUserIdWithPackage(@Param("userId") Long userId, Pageable pageable);

    @Query(value = "SELECT b FROM Booking b JOIN FETCH b.tourPackage JOIN FETCH b.user ORDER BY b.createdAt DESC",
           countQuery = "SELECT COUNT(b) FROM Booking b")
    Page<Booking> findAllWithPackageAndUser(Pageable pageable);

    @Query("SELECT b FROM Booking b " +
           "JOIN FETCH b.tourPackage " +
           "JOIN FETCH b.user " +
           "LEFT JOIN FETCH b.hotelOption " +
           "LEFT JOIN FETCH b.assignedAgent " +
           "WHERE b.bookingReference = :ref")
    Optional<Booking> findByReferenceWithDetails(@Param("ref") String bookingReference);

    Page<Booking> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    Page<Booking> findByAssignedAgentIdOrderByCreatedAtDesc(Long agentId, Pageable pageable);

    Page<Booking> findByBookingStatusOrderByCreatedAtDesc(BookingStatus status, Pageable pageable);

    long countByBookingStatus(BookingStatus status);

    long countByUserIdAndBookingStatus(Long userId, BookingStatus status);
}
