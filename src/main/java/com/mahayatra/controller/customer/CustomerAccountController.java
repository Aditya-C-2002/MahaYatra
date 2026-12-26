package com.mahayatra.controller.customer;

import com.mahayatra.dto.ChangePasswordForm;
import com.mahayatra.dto.ProfileUpdateForm;
import com.mahayatra.entity.User;
import com.mahayatra.enums.BookingStatus;
import com.mahayatra.repository.BookingRepository;
import com.mahayatra.repository.PaymentRepository;
import com.mahayatra.security.CustomUserDetails;
import com.mahayatra.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Handles the customer dashboard and shared authenticated account/profile routes.
 */
@Controller
public class CustomerAccountController {

    private final UserService userService;
    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;

    public CustomerAccountController(UserService userService,
                                     BookingRepository bookingRepository,
                                     PaymentRepository paymentRepository) {
        this.userService = userService;
        this.bookingRepository = bookingRepository;
        this.paymentRepository = paymentRepository;
    }

    @GetMapping("/customer/dashboard")
    public String dashboard(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        var bookings = bookingRepository.findByUserIdOrderByCreatedAtDesc(principal.getId(), PageRequest.of(0, 5));
        long totalBookings = bookings.getTotalElements();
        long pendingCount = bookingRepository.countByUserIdAndBookingStatus(principal.getId(), BookingStatus.PENDING_PAYMENT);
        long confirmedCount = bookingRepository.countByUserIdAndBookingStatus(principal.getId(), BookingStatus.CONFIRMED);
        long totalPayments = paymentRepository
                .findByBookingUserIdOrderByCreatedAtDesc(principal.getId(), PageRequest.of(0, 1))
                .getTotalElements();

        model.addAttribute("pageTitle", "My Dashboard — MahaYatra");
        model.addAttribute("activeNav", "dashboard");
        model.addAttribute("activeSide", "dashboard");
        model.addAttribute("user", userService.getById(principal.getId()));
        model.addAttribute("recentBookings", bookings.getContent());
        model.addAttribute("totalBookings", totalBookings);
        model.addAttribute("pendingCount", pendingCount);
        model.addAttribute("confirmedCount", confirmedCount);
        model.addAttribute("totalPayments", totalPayments);
        return "customer/dashboard";
    }

    @GetMapping("/account/profile")
    public String viewProfile(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        model.addAttribute("pageTitle", "My Profile — MahaYatra");
        model.addAttribute("activeNav", "profile");
        model.addAttribute("activeSide", "profile");
        model.addAttribute("user", userService.getById(principal.getId()));
        return "customer/profile";
    }

    @GetMapping("/account/profile/edit")
    public String editProfileForm(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        User user = userService.getById(principal.getId());
        if (!model.containsAttribute("profileForm")) {
            ProfileUpdateForm form = new ProfileUpdateForm();
            form.setFullName(user.getFullName());
            form.setPhone(user.getPhone());
            form.setAddress(user.getAddress());
            model.addAttribute("profileForm", form);
        }
        model.addAttribute("pageTitle", "Edit Profile — MahaYatra");
        model.addAttribute("activeNav", "profile");
        model.addAttribute("activeSide", "profile");
        return "customer/edit-profile";
    }

    @PostMapping("/account/profile/edit")
    public String editProfileSubmit(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @ModelAttribute("profileForm") ProfileUpdateForm form,
            BindingResult bindingResult,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes,
            Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("pageTitle", "Edit Profile — MahaYatra");
            model.addAttribute("activeNav", "profile");
            model.addAttribute("activeSide", "profile");
            return "customer/edit-profile";
        }
        User updated = userService.updateProfile(principal.getId(), form);

        // Refresh the session principal so the navbar immediately reflects the updated name
        CustomUserDetails refreshed = principal.withFullName(updated.getFullName());
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                refreshed, null, refreshed.getAuthorities());
        SecurityContext context = SecurityContextHolder.getContext();
        context.setAuthentication(auth);
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
        }

        redirectAttributes.addFlashAttribute("successMessage", "Your profile has been updated.");
        return "redirect:/account/profile";
    }

    @GetMapping("/account/change-password")
    public String changePasswordForm(Model model) {
        if (!model.containsAttribute("passwordForm")) {
            model.addAttribute("passwordForm", new ChangePasswordForm());
        }
        model.addAttribute("pageTitle", "Change Password — MahaYatra");
        model.addAttribute("activeNav", "profile");
        model.addAttribute("activeSide", "password");
        return "customer/change-password";
    }

    @PostMapping("/account/change-password")
    public String changePasswordSubmit(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Valid @ModelAttribute("passwordForm") ChangePasswordForm form,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes,
            Model model) {
        if (form.getNewPassword() != null && !form.getNewPassword().equals(form.getConfirmNewPassword())) {
            bindingResult.rejectValue("confirmNewPassword", "password.mismatch", "New passwords do not match");
        }
        if (bindingResult.hasErrors()) {
            model.addAttribute("pageTitle", "Change Password — MahaYatra");
            model.addAttribute("activeNav", "profile");
            model.addAttribute("activeSide", "password");
            return "customer/change-password";
        }
        boolean changed = userService.changePassword(principal.getId(), form.getCurrentPassword(), form.getNewPassword());
        if (!changed) {
            bindingResult.rejectValue("currentPassword", "password.invalid", "Current password is incorrect");
            model.addAttribute("pageTitle", "Change Password — MahaYatra");
            model.addAttribute("activeNav", "profile");
            model.addAttribute("activeSide", "password");
            return "customer/change-password";
        }
        redirectAttributes.addFlashAttribute("successMessage", "Password updated successfully.");
        return "redirect:/account/profile";
    }
}
