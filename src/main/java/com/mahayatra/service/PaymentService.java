package com.mahayatra.service;

import com.mahayatra.entity.Booking;
import com.mahayatra.entity.Payment;
import com.mahayatra.enums.BookingStatus;
import com.mahayatra.enums.PaymentStatus;
import com.mahayatra.repository.BookingGuestRepository;
import com.mahayatra.repository.BookingRepository;
import com.mahayatra.repository.PaymentRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Orchestrates payment initiation, backend gateway verification, and booking confirmation.
 */
@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final BookingRepository bookingRepository;
    private final BookingGuestRepository bookingGuestRepository;
    private final BookingService bookingService;
    private final PaymentGateway paymentGateway;

    public PaymentService(PaymentRepository paymentRepository,
                          BookingRepository bookingRepository,
                          BookingGuestRepository bookingGuestRepository,
                          BookingService bookingService,
                          PaymentGateway paymentGateway) {
        this.paymentRepository = paymentRepository;
        this.bookingRepository = bookingRepository;
        this.bookingGuestRepository = bookingGuestRepository;
        this.bookingService = bookingService;
        this.paymentGateway = paymentGateway;
    }

    @Transactional(readOnly = true)
    public Page<Payment> findCustomerPayments(Long userId, int page, int size) {
        return paymentRepository.findCustomerPaymentsWithBooking(userId, PageRequest.of(Math.max(page, 0), size));
    }

    @Transactional(readOnly = true)
    public List<Payment> findBookingPayments(Long bookingId) {
        return paymentRepository.findByBookingIdOrderByCreatedAtDesc(bookingId);
    }

    @Transactional
    public Payment processBookingPayment(String bookingRef, Long userId, String simulatedOutcome) {
        Booking booking = bookingService.getCustomerBooking(bookingRef, userId);

        if (booking.getBookingStatus() != BookingStatus.PENDING_PAYMENT) {
            throw new IllegalStateException("Payment is only allowed for bookings in PENDING_PAYMENT status.");
        }

        int requiredTravelers = booking.getAdultCount() + booking.getChildCount();
        int addedTravelers = bookingGuestRepository.findByBookingIdOrderByIdAsc(booking.getId()).size();
        if (addedTravelers < requiredTravelers) {
            throw new IllegalStateException(
                    "Please add all " + requiredTravelers + " traveler(s) before proceeding to payment.");
        }

        String txRef = "TXN-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
        Payment payment = new Payment();
        payment.setBooking(booking);
        payment.setTransactionRef(txRef);
        payment.setGatewayName(paymentGateway.gatewayName());
        payment.setAmount(booking.getTotalAmount());
        payment.setCurrency("INR");
        payment.setStatus(PaymentStatus.INITIATED);

        PaymentGateway.GatewayResult result = paymentGateway.processPayment(
                txRef, booking.getTotalAmount(), simulatedOutcome);
        payment.setGatewayOrderId(result.gatewayOrderId());

        if (result.success()) {
            payment.setGatewayPaymentId(result.gatewayPaymentId());
            payment.setStatus(PaymentStatus.SUCCESS);
            payment.setPaidAt(Instant.now());
            booking.setBookingStatus(BookingStatus.CONFIRMED);
            bookingRepository.save(booking);
        } else {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureReason(result.failureReason());
        }

        return paymentRepository.save(payment);
    }
}
