package com.mahayatra.controller.auth;

import com.mahayatra.entity.User;
import com.mahayatra.enums.RoleName;
import com.mahayatra.repository.UserRepository;
import com.mahayatra.security.JwtTokenService;
import com.mahayatra.security.RoleJwtAuthenticationFilter;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.Duration;

/**
 * Dedicated role-scoped JWT login and logout endpoints so Admin, Travel Agent,
 * and Customer can stay logged in simultaneously across separate tabs in one browser.
 */
@Controller
public class PortalAuthController {

    private static final Duration COOKIE_TTL = Duration.ofHours(8);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;
    private final boolean secureCookie;

    public PortalAuthController(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenService jwtTokenService,
            @Value("${app.jwt.secure-cookie:false}") boolean secureCookie) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
        this.secureCookie = secureCookie;
    }

    // --- Admin Portal Login/Logout ---
    @GetMapping("/admin/login")
    public String adminLoginPage(@RequestParam(required = false) String logout, Model model) {
        populatePortalModel(model, "Admin Portal Login", "/admin/login",
                "Uses isolated MY_ADMIN_JWT cookie (Path=/admin).", logout);
        return "auth/portal-login";
    }

    @PostMapping("/admin/login")
    public String adminLoginSubmit(@RequestParam String email,
                                   @RequestParam String password,
                                   HttpServletResponse response,
                                   Model model) {
        return handlePortalLogin(email, password, RoleJwtAuthenticationFilter.ADMIN_PORTAL,
                RoleJwtAuthenticationFilter.ADMIN_COOKIE, "/admin", "/admin/dashboard",
                "Admin Portal Login", "/admin/login",
                "Uses isolated MY_ADMIN_JWT cookie (Path=/admin).", response, model);
    }

    @PostMapping("/admin/logout")
    public String adminLogout(HttpServletResponse response) {
        clearCookie(response, RoleJwtAuthenticationFilter.ADMIN_COOKIE, "/admin");
        return "redirect:/admin/login?logout";
    }

    // --- Agent Portal Login/Logout ---
    @GetMapping("/agent/login")
    public String agentLoginPage(@RequestParam(required = false) String logout, Model model) {
        populatePortalModel(model, "Travel Agent Portal Login", "/agent/login",
                "Uses isolated MY_AGENT_JWT cookie (Path=/agent).", logout);
        return "auth/portal-login";
    }

    @PostMapping("/agent/login")
    public String agentLoginSubmit(@RequestParam String email,
                                   @RequestParam String password,
                                   HttpServletResponse response,
                                   Model model) {
        return handlePortalLogin(email, password, RoleJwtAuthenticationFilter.AGENT_PORTAL,
                RoleJwtAuthenticationFilter.AGENT_COOKIE, "/agent", "/agent/dashboard",
                "Travel Agent Portal Login", "/agent/login",
                "Uses isolated MY_AGENT_JWT cookie (Path=/agent).", response, model);
    }

    @PostMapping("/agent/logout")
    public String agentLogout(HttpServletResponse response) {
        clearCookie(response, RoleJwtAuthenticationFilter.AGENT_COOKIE, "/agent");
        return "redirect:/agent/login?logout";
    }

    // --- Customer Portal Login/Logout ---
    @GetMapping("/customer/login")
    public String customerLoginPage(@RequestParam(required = false) String logout, Model model) {
        populatePortalModel(model, "Customer Portal Login", "/customer/login",
                "Uses isolated MY_CUSTOMER_JWT cookie (Path=/customer).", logout);
        return "auth/portal-login";
    }

    @PostMapping("/customer/login")
    public String customerLoginSubmit(@RequestParam String email,
                                      @RequestParam String password,
                                      HttpServletResponse response,
                                      Model model) {
        return handlePortalLogin(email, password, RoleJwtAuthenticationFilter.CUSTOMER_PORTAL,
                RoleJwtAuthenticationFilter.CUSTOMER_COOKIE, "/customer", "/customer/dashboard",
                "Customer Portal Login", "/customer/login",
                "Uses isolated MY_CUSTOMER_JWT cookie (Path=/customer).", response, model);
    }

    @PostMapping("/customer/logout")
    public String customerLogout(HttpServletResponse response) {
        clearCookie(response, RoleJwtAuthenticationFilter.CUSTOMER_COOKIE, "/customer");
        return "redirect:/customer/login?logout";
    }

    private String handlePortalLogin(String email,
                                     String password,
                                     String portal,
                                     String cookieName,
                                     String cookiePath,
                                     String successRedirect,
                                     String title,
                                     String actionUrl,
                                     String hint,
                                     HttpServletResponse response,
                                     Model model) {
        String normalizedEmail = email == null ? "" : email.trim().toLowerCase();
        User user = userRepository.findByEmailWithRoles(normalizedEmail).orElse(null);

        if (user == null || !user.isEnabled() || !passwordEncoder.matches(password, user.getPasswordHash())) {
            populatePortalModel(model, title, actionUrl, hint, null);
            model.addAttribute("errorMessage", "Invalid email or password.");
            return "auth/portal-login";
        }
        if (!hasRoleForPortal(user, portal)) {
            populatePortalModel(model, title, actionUrl, hint, null);
            model.addAttribute("errorMessage", "This account does not have permission for the " + portal + " portal.");
            return "auth/portal-login";
        }

        String token = jwtTokenService.issueToken(user.getEmail(), portal);
        ResponseCookie cookie = ResponseCookie.from(cookieName, token)
                .httpOnly(true)
                .secure(secureCookie)
                .sameSite("Lax")
                .path(cookiePath)
                .maxAge(COOKIE_TTL)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
        return "redirect:" + successRedirect;
    }

    private void clearCookie(HttpServletResponse response, String cookieName, String cookiePath) {
        ResponseCookie expired = ResponseCookie.from(cookieName, "")
                .httpOnly(true)
                .secure(secureCookie)
                .sameSite("Lax")
                .path(cookiePath)
                .maxAge(Duration.ZERO)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, expired.toString());
    }

    private boolean hasRoleForPortal(User user, String portal) {
        return switch (portal) {
            case RoleJwtAuthenticationFilter.ADMIN_PORTAL ->
                    user.getRoles().stream().anyMatch(r -> r.getName() == RoleName.ROLE_ADMIN);
            case RoleJwtAuthenticationFilter.AGENT_PORTAL ->
                    user.getRoles().stream().anyMatch(r -> r.getName() == RoleName.ROLE_TRAVEL_AGENT || r.getName() == RoleName.ROLE_ADMIN);
            case RoleJwtAuthenticationFilter.CUSTOMER_PORTAL ->
                    user.getRoles().stream().anyMatch(r -> r.getName() == RoleName.ROLE_CUSTOMER);
            default -> false;
        };
    }

    private void populatePortalModel(Model model, String title, String actionUrl, String hint, String logout) {
        model.addAttribute("pageTitle", title + " — MahaYatra");
        model.addAttribute("activeNav", "login");
        model.addAttribute("portalTitle", title);
        model.addAttribute("formAction", actionUrl);
        model.addAttribute("portalHint", hint);
        if (logout != null) {
            model.addAttribute("successMessage", "Logged out of this portal tab. Your other portal tabs remain active.");
        }
    }
}
