package com.mahayatra.service;

import com.mahayatra.entity.Booking;
import com.mahayatra.entity.Payment;
import com.mahayatra.enums.BookingStatus;
import com.mahayatra.enums.PaymentStatus;
import com.mahayatra.exception.ResourceNotFoundException;
import com.mahayatra.repository.BookingGuestRepository;
import com.mahayatra.repository.BookingRepository;
import com.mahayatra.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Atomic Razorpay Test/Live checkout flow matching server-side order creation
 * and constant-time HMAC-SHA256 signature verification.
 */
@Service
public class RazorpayCheckoutService {

    private final RazorpayService razorpayService;
    private final BookingService bookingService;
    private final BookingRepository bookingRepository;
    private final BookingGuestRepository bookingGuestRepository;
    private final PaymentRepository paymentRepository;

    public RazorpayCheckoutService(RazorpayService razorpayService,
                                   BookingService bookingService,
                                   BookingRepository bookingRepository,
                                   BookingGuestRepository bookingGuestRepository,
                                   PaymentRepository paymentRepository) {
        this.razorpayService = razorpayService;
        this.bookingService = bookingService;
        this.bookingRepository = bookingRepository;
        this.bookingGuestRepository = bookingGuestRepository;
        this.paymentRepository = paymentRepository;
    }

    @Transactional
    public RazorpayOrderDto createOrderForBooking(String bookingRef, Long userId) {
        Booking booking = bookingService.getCustomerBooking(bookingRef, userId);
        if (booking.getBookingStatus() != BookingStatus.PENDING_PAYMENT) {
            throw new IllegalStateException("Payment is only allowed for bookings in PENDING_PAYMENT status.");
        }
        int required = booking.getAdultCount() + booking.getChildCount();
        int added = bookingGuestRepository.findByBookingIdOrderByIdAsc(booking.getId()).size();
        if (added < required) {
            throw new IllegalStateException("Please add all " + required + " traveler(s) before proceeding to payment.");
        }

        String txRef = "TXN-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
        String orderId = razorpayService.createOrder(txRef, booking.getTotalAmount());
        long amountInPaise = razorpayService.toPaise(booking.getTotalAmount());

        Payment payment = new Payment();
        payment.setBooking(booking);
        payment.setTransactionRef(txRef);
        payment.setGatewayName("RAZORPAY");
        payment.setGatewayOrderId(orderId);
        payment.setAmount(booking.getTotalAmount());
        payment.setCurrency("INR");
        payment.setStatus(PaymentStatus.INITIATED);
        paymentRepository.save(payment);

        return new RazorpayOrderDto(
                razorpayService.getKeyId(),
                orderId,
                amountInPaise,
                booking.getTotalAmount(),
                "INR",
                booking.getBookingReference(),
                booking.getTourPackage().getTitle(),
                booking.getUser().getFullName(),
                booking.getUser().getEmail(),
                booking.getUser().getPhone() == null ? "" : booking.getUser().getPhone()
        );
    }

    @Transactional
    public Payment verifyAndConfirm(String bookingRef,
                                    Long userId,
                                    String razorpayOrderId,
                                    String razorpayPaymentId,
                                    String razorpaySignature) {
        Booking booking = bookingService.getCustomerBooking(bookingRef, userId);
        Payment payment = paymentRepository.findByGatewayOrderId(razorpayOrderId)
                .filter(p -> p.getBooking().getId().equals(booking.getId()))
                .orElseThrow(() -> new ResourceNotFoundException("Payment order not found for this booking."));

        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            return payment;
        }

        if (!razorpayService.verifySignature(razorpayOrderId, razorpayPaymentId, razorpaySignature)) {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureReason("Invalid Razorpay payment signature.");
            return paymentRepository.save(payment);
        }

        payment.setGatewayPaymentId(razorpayPaymentId.trim());
        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setPaidAt(Instant.now());
        payment.setFailureReason(null);
        booking.setBookingStatus(BookingStatus.CONFIRMED);
        bookingRepository.save(booking);
        return paymentRepository.save(payment);
    }

    public record RazorpayOrderDto(
            String keyId,
            String orderId,
            long amountInPaise,
            BigDecimal amount,
            String currency,
            String bookingReference,
            String packageTitle,
            String customerName,
            String customerEmail,
            String customerPhone) {
    }
}
