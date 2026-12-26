package com.mahayatra.repository;

import com.mahayatra.entity.Payment;
import com.mahayatra.enums.PaymentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByTransactionRef(String transactionRef);

    Optional<Payment> findByGatewayOrderId(String gatewayOrderId);

    List<Payment> findByBookingIdOrderByCreatedAtDesc(Long bookingId);

    boolean existsByBookingIdAndStatus(Long bookingId, PaymentStatus status);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE p.status = com.mahayatra.enums.PaymentStatus.SUCCESS")
    BigDecimal sumSuccessfulPayments();

    Page<Payment> findByBookingUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    @Query(value = "SELECT p FROM Payment p JOIN FETCH p.booking b JOIN FETCH b.tourPackage WHERE b.user.id = :userId ORDER BY p.createdAt DESC",
           countQuery = "SELECT COUNT(p) FROM Payment p WHERE p.booking.user.id = :userId")
    Page<Payment> findCustomerPaymentsWithBooking(@Param("userId") Long userId, Pageable pageable);

    @Query(value = "SELECT p FROM Payment p JOIN FETCH p.booking b JOIN FETCH b.user ORDER BY p.createdAt DESC",
           countQuery = "SELECT COUNT(p) FROM Payment p")
    Page<Payment> findAllWithBookingAndUser(Pageable pageable);
}
