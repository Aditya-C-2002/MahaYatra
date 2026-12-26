package com.mahayatra.controller.admin;

import com.mahayatra.entity.Booking;
import com.mahayatra.entity.Role;
import com.mahayatra.entity.User;
import com.mahayatra.enums.BookingStatus;
import com.mahayatra.enums.InquiryStatus;
import com.mahayatra.enums.PaymentStatus;
import com.mahayatra.enums.ReviewStatus;
import com.mahayatra.enums.RoleName;
import com.mahayatra.exception.ResourceNotFoundException;
import com.mahayatra.repository.BookingRepository;
import com.mahayatra.repository.ContactInquiryRepository;
import com.mahayatra.repository.DestinationRepository;
import com.mahayatra.repository.PaymentRepository;
import com.mahayatra.repository.ReviewRepository;
import com.mahayatra.repository.RoleRepository;
import com.mahayatra.repository.TourPackageRepository;
import com.mahayatra.repository.UserRepository;
import com.mahayatra.security.CustomUserDetails;
import com.mahayatra.service.NotificationClient;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Administrator portal for managing users, roles, bookings, cancellations, payments, reviews, and reports.
 * Strictly protected by ROLE_ADMIN in SecurityConfig.
 */
@Controller
@RequestMapping("/admin")
public class AdminPortalController {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final TourPackageRepository tourPackageRepository;
    private final DestinationRepository destinationRepository;
    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final ReviewRepository reviewRepository;
    private final ContactInquiryRepository inquiryRepository;
    private final NotificationClient notificationClient;

    public AdminPortalController(UserRepository userRepository,
                                 RoleRepository roleRepository,
                                 TourPackageRepository tourPackageRepository,
                                 DestinationRepository destinationRepository,
                                 BookingRepository bookingRepository,
                                 PaymentRepository paymentRepository,
                                 ReviewRepository reviewRepository,
                                 ContactInquiryRepository inquiryRepository,
                                 NotificationClient notificationClient) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.tourPackageRepository = tourPackageRepository;
        this.destinationRepository = destinationRepository;
        this.bookingRepository = bookingRepository;
        this.paymentRepository = paymentRepository;
        this.reviewRepository = reviewRepository;
        this.inquiryRepository = inquiryRepository;
        this.notificationClient = notificationClient;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("pageTitle", "Admin Dashboard — MahaYatra");
        model.addAttribute("activeSide", "dashboard");
        model.addAttribute("userCount", userRepository.count());
        model.addAttribute("packageCount", tourPackageRepository.count());
        model.addAttribute("destinationCount", destinationRepository.count());
        model.addAttribute("bookingCount", bookingRepository.count());
        model.addAttribute("cancelReqCount", bookingRepository.countByBookingStatus(BookingStatus.CANCELLATION_REQUESTED));
        model.addAttribute("pendingReviewCount", reviewRepository.countByStatus(ReviewStatus.PENDING));
        model.addAttribute("newInquiryCount", inquiryRepository.countByStatus(InquiryStatus.NEW));
        model.addAttribute("recentBookings", bookingRepository.findAllWithPackageAndUser(PageRequest.of(0, 6)).getContent());
        return "admin/dashboard";
    }

    // --- Users & Roles ---
    @GetMapping("/users")
    public String users(Model model) {
        model.addAttribute("pageTitle", "Users & Roles — Admin");
        model.addAttribute("activeSide", "users");
        model.addAttribute("users", userRepository.findAllWithRoles());
        model.addAttribute("allRoles", RoleName.values());
        return "admin/users";
    }

    @PostMapping("/users/{id}/toggle-enabled")
    @Transactional
    public String toggleUserEnabled(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes) {
        if (principal.getId().equals(id)) {
            redirectAttributes.addFlashAttribute("errorMessage", "You cannot disable your own administrator account.");
            return "redirect:/admin/users";
        }
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setEnabled(!user.isEnabled());
        userRepository.save(user);
        redirectAttributes.addFlashAttribute("successMessage",
                "Updated status for " + user.getEmail() + " to " + (user.isEnabled() ? "Enabled" : "Disabled"));
        return "redirect:/admin/users";
    }

    @PostMapping("/users/{id}/role")
    @Transactional
    public String updateUserRole(
            @PathVariable Long id,
            @RequestParam RoleName roleName,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes) {
        if (principal.getId().equals(id) && roleName != RoleName.ROLE_ADMIN) {
            redirectAttributes.addFlashAttribute("errorMessage", "You cannot remove ROLE_ADMIN from your own account.");
            return "redirect:/admin/users";
        }
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + roleName));
        Set<Role> newRoles = new HashSet<>();
        newRoles.add(role);
        user.setRoles(newRoles);
        userRepository.save(user);
        redirectAttributes.addFlashAttribute("successMessage", "Assigned " + roleName + " to " + user.getEmail());
        return "redirect:/admin/users";
    }

    // --- Bookings & Cancellation Approval ---
    @GetMapping("/bookings")
    public String bookings(@RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("pageTitle", "All Bookings — Admin");
        model.addAttribute("activeSide", "bookings");
        model.addAttribute("bookingPage", bookingRepository.findAllWithPackageAndUser(PageRequest.of(Math.max(page, 0), 15)));
        return "admin/bookings";
    }

    @PostMapping("/bookings/{ref}/cancellation")
    @Transactional
    public String handleCancellation(
            @PathVariable String ref,
            @RequestParam String decision,
            RedirectAttributes redirectAttributes) {
        Booking booking = bookingRepository.findByReferenceWithDetails(ref)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
        if (booking.getBookingStatus() != BookingStatus.CANCELLATION_REQUESTED) {
            redirectAttributes.addFlashAttribute("warningMessage", "Booking is not awaiting cancellation review.");
            return "redirect:/admin/bookings";
        }
        String emailBody;
        if ("approve".equalsIgnoreCase(decision)) {
            booking.setBookingStatus(BookingStatus.CANCELLED);
            redirectAttributes.addFlashAttribute("successMessage", "Cancellation approved for " + ref);
            emailBody = "Your cancellation request for booking " + ref + " has been approved. Status is now CANCELLED.";
        } else {
            // Restore CONFIRMED if the booking already has a successful payment; otherwise PENDING_PAYMENT
            boolean alreadyPaid = paymentRepository.existsByBookingIdAndStatus(booking.getId(), PaymentStatus.SUCCESS);
            booking.setBookingStatus(alreadyPaid ? BookingStatus.CONFIRMED : BookingStatus.PENDING_PAYMENT);
            redirectAttributes.addFlashAttribute("successMessage", "Cancellation rejected for " + ref);
            emailBody = "Your cancellation request for booking " + ref + " was declined. Current status: " + booking.getBookingStatus() + ".";
        }
        bookingRepository.save(booking);
        notificationClient.sendEmailAsync(
                booking.getUser().getEmail(),
                "Cancellation Update — " + ref,
                "Namaste " + booking.getUser().getFullName() + ",\n\n" + emailBody + "\n\n— MahaYatra Team");
        return "redirect:/admin/bookings";
    }

    // --- Payments ---
    @GetMapping("/payments")
    public String payments(@RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("pageTitle", "Payments — Admin");
        model.addAttribute("activeSide", "payments");
        model.addAttribute("paymentPage", paymentRepository.findAllWithBookingAndUser(PageRequest.of(Math.max(page, 0), 15)));
        return "admin/payments";
    }

    // --- Reviews Moderation ---
    @GetMapping("/reviews")
    public String reviews(@RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("pageTitle", "Review Moderation — Admin");
        model.addAttribute("activeSide", "reviews");
        model.addAttribute("reviewPage", reviewRepository.findAllWithDetails(PageRequest.of(Math.max(page, 0), 15)));
        return "admin/reviews";
    }

    @PostMapping("/reviews/{id}/status")
    @Transactional
    public String moderateReview(
            @PathVariable Long id,
            @RequestParam ReviewStatus status,
            RedirectAttributes redirectAttributes) {
        var review = reviewRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Review not found"));
        review.setStatus(status);
        reviewRepository.save(review);
        redirectAttributes.addFlashAttribute("successMessage", "Review #" + id + " marked " + status);
        return "redirect:/admin/reviews";
    }

    // --- Summary Reports ---
    @GetMapping("/reports")
    @Transactional(readOnly = true)
    public String reports(Model model) {
        Map<BookingStatus, Long> statusCounts = new EnumMap<>(BookingStatus.class);
        for (BookingStatus status : BookingStatus.values()) {
            statusCounts.put(status, bookingRepository.countByBookingStatus(status));
        }
        // Sum only actual collected payments (never unpaid bookings manually switched to CONFIRMED)
        BigDecimal confirmedRevenue = paymentRepository.sumSuccessfulPayments();

        model.addAttribute("pageTitle", "Reports — Admin");
        model.addAttribute("activeSide", "reports");
        model.addAttribute("statusCounts", statusCounts);
        model.addAttribute("confirmedRevenue", confirmedRevenue);
        model.addAttribute("totalBookings", bookingRepository.count());
        model.addAttribute("totalUsers", userRepository.count());
        return "admin/reports";
    }
}
