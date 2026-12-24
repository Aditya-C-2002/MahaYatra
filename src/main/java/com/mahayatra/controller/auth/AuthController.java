package com.mahayatra.controller.auth;

import com.mahayatra.dto.RegisterForm;
import com.mahayatra.service.UserService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Handles login, customer registration, forgot password, and access denied views.
 */
@Controller
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/login")
    public String loginPage(
            @RequestParam(required = false) String error,
            @RequestParam(required = false) String logout,
            Model model) {
        model.addAttribute("pageTitle", "Login — MahaYatra");
        model.addAttribute("activeNav", "login");
        if (error != null) {
            model.addAttribute("errorMessage", "Invalid email or password. Please try again.");
        }
        if (logout != null) {
            model.addAttribute("successMessage", "You have been logged out safely.");
        }
        return "auth/login";
    }

    @GetMapping("/register")
    public String registerPage(Model model) {
        model.addAttribute("pageTitle", "Create Account — MahaYatra");
        model.addAttribute("activeNav", "register");
        if (!model.containsAttribute("registerForm")) {
            model.addAttribute("registerForm", new RegisterForm());
        }
        return "auth/register";
    }

    @PostMapping("/register")
    public String registerSubmit(
            @Valid @ModelAttribute("registerForm") RegisterForm form,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes,
            Model model) {

        if (form.getPassword() != null && !form.getPassword().equals(form.getConfirmPassword())) {
            bindingResult.rejectValue("confirmPassword", "password.mismatch", "Passwords do not match");
        }
        if (form.getEmail() != null && !form.getEmail().isBlank() && userService.emailExists(form.getEmail())) {
            bindingResult.rejectValue("email", "email.exists", "An account with this email already exists");
        }
        if (form.getUsername() != null && !form.getUsername().isBlank() && userService.usernameExists(form.getUsername())) {
            bindingResult.rejectValue("username", "username.exists", "This username is already taken");
        }

        if (bindingResult.hasErrors()) {
            model.addAttribute("pageTitle", "Create Account — MahaYatra");
            model.addAttribute("activeNav", "register");
            return "auth/register";
        }

        userService.registerCustomer(form);
        redirectAttributes.addFlashAttribute("successMessage",
                "Account created successfully! Please log in with your email and password.");
        return "redirect:/login";
    }

    @GetMapping("/forgot-password")
    public String forgotPasswordPage(Model model) {
        model.addAttribute("pageTitle", "Forgot Password — MahaYatra");
        model.addAttribute("activeNav", "");
        return "auth/forgot-password";
    }

    @GetMapping("/error/403")
    public String accessDeniedPage(Model model) {
        model.addAttribute("pageTitle", "403 Access Denied — MahaYatra");
        return "error/403";
    }
}
