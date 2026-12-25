package com.mahayatra.controller.customer;

import com.mahayatra.entity.Booking;
import com.mahayatra.entity.Payment;
import com.mahayatra.security.CustomUserDetails;
import com.mahayatra.service.BookingService;
import com.mahayatra.service.PaymentService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Customer payment routes powered by the PaymentGateway abstraction (Mock in dev).
 */
@Controller
@RequestMapping("/customer/payments")
public class PaymentController {

    private final PaymentService paymentService;
    private final BookingService bookingService;

    public PaymentController(PaymentService paymentService, BookingService bookingService) {
        this.paymentService = paymentService;
        this.bookingService = bookingService;
    }

    @GetMapping
    public String paymentHistory(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam(defaultValue = "0") int page,
            Model model) {
        model.addAttribute("pageTitle", "Payment History — MahaYatra");
        model.addAttribute("activeNav", "dashboard");
        model.addAttribute("activeSide", "payments");
        model.addAttribute("paymentPage", paymentService.findCustomerPayments(principal.getId(), page, 12));
        return "customer/payments";
    }

    @GetMapping("/{ref}")
    public String checkoutPage(
            @PathVariable String ref,
            @AuthenticationPrincipal CustomUserDetails principal,
            Model model) {
        Booking booking = bookingService.getCustomerBooking(ref, principal.getId());
        int required = booking.getAdultCount() + booking.getChildCount();
        int added = bookingService.findGuests(booking.getId()).size();

        model.addAttribute("pageTitle", "Payment — " + ref);
        model.addAttribute("activeNav", "dashboard");
        model.addAttribute("activeSide", "bookings");
        model.addAttribute("booking", booking);
        model.addAttribute("readyToPay", added >= required);
        model.addAttribute("requiredTravelers", required);
        model.addAttribute("addedTravelers", added);
        model.addAttribute("attempts", paymentService.findBookingPayments(booking.getId()));
        return "customer/payment-checkout";
    }

    @PostMapping("/{ref}/process")
    public String processPayment(
            @PathVariable String ref,
            @RequestParam(defaultValue = "success") String outcome,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes,
            Model model) {
        try {
            Payment payment = paymentService.processBookingPayment(ref, principal.getId(), outcome);
            Booking booking = bookingService.getCustomerBooking(ref, principal.getId());
            model.addAttribute("pageTitle", "Payment Result — " + ref);
            model.addAttribute("activeNav", "dashboard");
            model.addAttribute("activeSide", "payments");
            model.addAttribute("payment", payment);
            model.addAttribute("booking", booking);
            return "customer/payment-result";
        } catch (IllegalStateException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/customer/payments/" + ref;
        }
    }
}
