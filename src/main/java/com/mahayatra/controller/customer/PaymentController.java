package com.mahayatra.controller.customer;

import com.mahayatra.entity.Booking;
import com.mahayatra.entity.Payment;
import com.mahayatra.security.CustomUserDetails;
import com.mahayatra.service.BookingService;
import com.mahayatra.service.NotificationClient;
import com.mahayatra.service.PaymentService;
import com.mahayatra.service.RazorpayCheckoutService;
import com.mahayatra.service.RazorpayService;
import com.mahayatra.enums.PaymentStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Map;

/**
 * Customer payment routes supporting both the Mock dev gateway and Razorpay Test/Live Checkout.
 */
@Controller
@RequestMapping("/customer/payments")
public class PaymentController {

    private final PaymentService paymentService;
    private final BookingService bookingService;
    private final RazorpayService razorpayService;
    private final RazorpayCheckoutService razorpayCheckoutService;
    private final NotificationClient notificationClient;

    public PaymentController(PaymentService paymentService,
                             BookingService bookingService,
                             RazorpayService razorpayService,
                             RazorpayCheckoutService razorpayCheckoutService,
                             NotificationClient notificationClient) {
        this.paymentService = paymentService;
        this.bookingService = bookingService;
        this.razorpayService = razorpayService;
        this.razorpayCheckoutService = razorpayCheckoutService;
        this.notificationClient = notificationClient;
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
        model.addAttribute("razorpayEnabled", razorpayService.isRazorpayEnabled());
        model.addAttribute("attempts", paymentService.findBookingPayments(booking.getId()));
        return "customer/payment-checkout";
    }

    @PostMapping("/{ref}/razorpay/order")
    @ResponseBody
    public ResponseEntity<?> createRazorpayOrder(
            @PathVariable String ref,
            @AuthenticationPrincipal CustomUserDetails principal) {
        try {
            return ResponseEntity.ok(razorpayCheckoutService.createOrderForBooking(ref, principal.getId()));
        } catch (IllegalStateException | IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
        }
    }

    @PostMapping("/{ref}/razorpay/verify")
    public String verifyRazorpayPayment(
            @PathVariable String ref,
            @RequestParam String razorpayOrderId,
            @RequestParam String razorpayPaymentId,
            @RequestParam String razorpaySignature,
            @AuthenticationPrincipal CustomUserDetails principal,
            Model model) {
        Payment payment = razorpayCheckoutService.verifyAndConfirm(
                ref, principal.getId(), razorpayOrderId, razorpayPaymentId, razorpaySignature);
        Booking booking = bookingService.getCustomerBooking(ref, principal.getId());
        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            notificationClient.sendEmailAsync(
                    booking.getUser().getEmail(),
                    "Booking Confirmed — " + booking.getBookingReference(),
                    "Namaste " + booking.getUser().getFullName() + ",\n\n"
                            + "Your payment of INR " + payment.getAmount() + " via " + payment.getGatewayName()
                            + " is verified.\nBooking Reference: " + booking.getBookingReference()
                            + "\nPackage: " + booking.getTourPackage().getTitle()
                            + "\nTravel Dates: " + booking.getTravelStartDate() + " to " + booking.getTravelEndDate()
                            + "\n\nThank you for choosing MahaYatra!");
        }
        model.addAttribute("pageTitle", "Payment Result — " + ref);
        model.addAttribute("activeNav", "dashboard");
        model.addAttribute("activeSide", "payments");
        model.addAttribute("payment", payment);
        model.addAttribute("booking", booking);
        return "customer/payment-result";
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
            if (payment.getStatus() == PaymentStatus.SUCCESS) {
                notificationClient.sendEmailAsync(
                        booking.getUser().getEmail(),
                        "Booking Confirmed — " + booking.getBookingReference(),
                        "Namaste " + booking.getUser().getFullName() + ",\n\n"
                                + "Your payment of INR " + payment.getAmount() + " via " + payment.getGatewayName()
                                + " is confirmed.\nBooking Reference: " + booking.getBookingReference()
                                + "\nPackage: " + booking.getTourPackage().getTitle()
                                + "\n\nThank you for choosing MahaYatra!");
            }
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
