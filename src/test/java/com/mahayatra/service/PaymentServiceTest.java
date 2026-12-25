package com.mahayatra.service;

import com.mahayatra.entity.Booking;
import com.mahayatra.entity.BookingGuest;
import com.mahayatra.entity.Payment;
import com.mahayatra.enums.BookingStatus;
import com.mahayatra.enums.PaymentStatus;
import com.mahayatra.repository.BookingGuestRepository;
import com.mahayatra.repository.BookingRepository;
import com.mahayatra.repository.PaymentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock private PaymentRepository paymentRepository;
    @Mock private BookingRepository bookingRepository;
    @Mock private BookingGuestRepository bookingGuestRepository;
    @Mock private BookingService bookingService;
    @Mock private PaymentGateway paymentGateway;

    @InjectMocks private PaymentService paymentService;

    @Test
    void processPaymentBlocksWhenTravelersIncomplete() {
        Booking booking = new Booking();
        booking.setId(10L);
        booking.setAdultCount(2);
        booking.setChildCount(0);
        booking.setBookingStatus(BookingStatus.PENDING_PAYMENT);

        when(bookingService.getCustomerBooking("MY-PAY-1", 1L)).thenReturn(booking);
        when(bookingGuestRepository.findByBookingIdOrderByIdAsc(10L)).thenReturn(List.of(new BookingGuest()));

        assertThrows(IllegalStateException.class,
                () -> paymentService.processBookingPayment("MY-PAY-1", 1L, "success"));
    }

    @Test
    void processPaymentConfirmsBookingOnGatewaySuccess() {
        Booking booking = readyBooking();
        when(bookingService.getCustomerBooking("MY-PAY-1", 1L)).thenReturn(booking);
        when(bookingGuestRepository.findByBookingIdOrderByIdAsc(10L)).thenReturn(List.of(new BookingGuest()));
        when(paymentGateway.gatewayName()).thenReturn("MOCK");
        when(paymentGateway.processPayment(anyString(), any(), anyString()))
                .thenReturn(new PaymentGateway.GatewayResult(true, "ord_1", "pay_1", null));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));

        Payment result = paymentService.processBookingPayment("MY-PAY-1", 1L, "success");

        assertEquals(PaymentStatus.SUCCESS, result.getStatus());
        assertEquals(BookingStatus.CONFIRMED, booking.getBookingStatus());
    }

    @Test
    void processPaymentKeepsBookingPendingOnFailure() {
        Booking booking = readyBooking();
        when(bookingService.getCustomerBooking("MY-PAY-1", 1L)).thenReturn(booking);
        when(bookingGuestRepository.findByBookingIdOrderByIdAsc(10L)).thenReturn(List.of(new BookingGuest()));
        when(paymentGateway.gatewayName()).thenReturn("MOCK");
        when(paymentGateway.processPayment(anyString(), any(), anyString()))
                .thenReturn(new PaymentGateway.GatewayResult(false, "ord_2", null, "Simulated failure"));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));

        Payment result = paymentService.processBookingPayment("MY-PAY-1", 1L, "fail");

        assertEquals(PaymentStatus.FAILED, result.getStatus());
        assertEquals(BookingStatus.PENDING_PAYMENT, booking.getBookingStatus());
    }

    private Booking readyBooking() {
        Booking b = new Booking();
        b.setId(10L);
        b.setAdultCount(1);
        b.setChildCount(0);
        b.setTotalAmount(new BigDecimal("16800.00"));
        b.setBookingStatus(BookingStatus.PENDING_PAYMENT);
        return b;
    }
}
