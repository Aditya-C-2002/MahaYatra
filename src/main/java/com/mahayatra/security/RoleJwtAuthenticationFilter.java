package com.mahayatra.security;

import com.mahayatra.entity.User;
import com.mahayatra.enums.RoleName;
import com.mahayatra.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

/**
 * Authenticates role-scoped HttpOnly JWT cookies independently per portal path:
 * - /admin/**    -> MY_ADMIN_JWT
 * - /agent/**    -> MY_AGENT_JWT
 * - /customer/** -> MY_CUSTOMER_JWT
 *
 * Allows Admin, Travel Agent, and Customer to stay logged in simultaneously
 * across different tabs in the same browser without interfering with each other
 * or with standard unified JSESSIONID login.
 */
@Component
public class RoleJwtAuthenticationFilter extends OncePerRequestFilter {

    public static final String ADMIN_COOKIE = "MY_ADMIN_JWT";
    public static final String AGENT_COOKIE = "MY_AGENT_JWT";
    public static final String CUSTOMER_COOKIE = "MY_CUSTOMER_JWT";

    public static final String ADMIN_PORTAL = "ADMIN";
    public static final String AGENT_PORTAL = "AGENT";
    public static final String CUSTOMER_PORTAL = "CUSTOMER";

    private final JwtTokenService jwtTokenService;
    private final UserRepository userRepository;

    public RoleJwtAuthenticationFilter(JwtTokenService jwtTokenService, UserRepository userRepository) {
        this.jwtTokenService = jwtTokenService;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI();
        if (path != null && !isPortalAuthPath(path)) {
            resolvePortal(path).ifPresent(target -> authenticateFromCookie(request, target));
        }
        filterChain.doFilter(request, response);
    }

    private void authenticateFromCookie(HttpServletRequest request, PortalTarget target) {
        String token = readCookie(request, target.cookieName());
        if (token == null) {
            return;
        }
        Optional<JwtTokenService.JwtClaims> claimsOpt = jwtTokenService.verifyToken(token, target.portal());
        if (claimsOpt.isEmpty()) {
            return;
        }
        User user = userRepository.findByEmailWithRoles(claimsOpt.get().email()).orElse(null);
        if (user == null || !user.isEnabled() || !hasPortalRole(user, target.portal())) {
            return;
        }
        CustomUserDetails principal = new CustomUserDetails(user);
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                principal, null, principal.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    private Optional<PortalTarget> resolvePortal(String path) {
        if (path.startsWith("/admin/")) {
            return Optional.of(new PortalTarget(ADMIN_PORTAL, ADMIN_COOKIE));
        }
        if (path.startsWith("/agent/")) {
            return Optional.of(new PortalTarget(AGENT_PORTAL, AGENT_COOKIE));
        }
        if (path.startsWith("/customer/")) {
            return Optional.of(new PortalTarget(CUSTOMER_PORTAL, CUSTOMER_COOKIE));
        }
        return Optional.empty();
    }

    private boolean isPortalAuthPath(String path) {
        return path.equals("/admin/login") || path.equals("/admin/logout")
                || path.equals("/agent/login") || path.equals("/agent/logout")
                || path.equals("/customer/login") || path.equals("/customer/logout");
    }

    private boolean hasPortalRole(User user, String portal) {
        return switch (portal) {
            case ADMIN_PORTAL -> user.getRoles().stream().anyMatch(r -> r.getName() == RoleName.ROLE_ADMIN);
            case AGENT_PORTAL -> user.getRoles().stream().anyMatch(
                    r -> r.getName() == RoleName.ROLE_TRAVEL_AGENT || r.getName() == RoleName.ROLE_ADMIN);
            case CUSTOMER_PORTAL -> user.getRoles().stream().anyMatch(r -> r.getName() == RoleName.ROLE_CUSTOMER);
            default -> false;
        };
    }

    private String readCookie(HttpServletRequest request, String name) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (name.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private record PortalTarget(String portal, String cookieName) {
    }
}
