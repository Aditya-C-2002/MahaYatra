package com.mahayatra;

import com.mahayatra.entity.Role;
import com.mahayatra.entity.User;
import com.mahayatra.enums.RoleName;
import com.mahayatra.security.CustomUserDetails;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Set;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
class MahaYatraApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    private CustomUserDetails mockPrincipal(RoleName roleName) {
        User u = new User();
        u.setId(999L);
        u.setFullName("Test User");
        u.setUsername("testuser");
        u.setEmail("test@mahayatra.local");
        u.setPasswordHash("unused");
        u.setEnabled(true);
        u.setRoles(Set.of(new Role(roleName, "Test role")));
        return new CustomUserDetails(u);
    }

    @Test
    void publicPagesRenderSuccessfully() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("public/home"))
                .andExpect(content().string(containsString("MahaYatra")));

        mockMvc.perform(get("/packages")).andExpect(status().isOk());
        mockMvc.perform(get("/destinations")).andExpect(status().isOk());
        mockMvc.perform(get("/about")).andExpect(status().isOk());
        mockMvc.perform(get("/faq")).andExpect(status().isOk());
        mockMvc.perform(get("/contact")).andExpect(status().isOk());
    }

    @Test
    void actuatorHealthEndpointIsUp() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("UP")));
    }

    @Test
    void unknownRouteReturns404() throws Exception {
        mockMvc.perform(get("/this-page-does-not-exist")
                        .with(user(mockPrincipal(RoleName.ROLE_CUSTOMER))))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"));
    }

    @Test
    void protectedPortalsRedirectAnonymousUsersToLogin() throws Exception {
        mockMvc.perform(get("/customer/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void customerCannotAccessAdminOrAgentPortals() throws Exception {
        mockMvc.perform(get("/admin/dashboard")
                        .with(user(mockPrincipal(RoleName.ROLE_CUSTOMER))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/agent/dashboard")
                        .with(user(mockPrincipal(RoleName.ROLE_CUSTOMER))))
                .andExpect(status().isForbidden());
    }

    @Test
    void agentCanAccessAgentPortalButNotAdminPortal() throws Exception {
        mockMvc.perform(get("/agent/dashboard")
                        .with(user(mockPrincipal(RoleName.ROLE_TRAVEL_AGENT))))
                .andExpect(status().isOk());
        mockMvc.perform(get("/admin/dashboard")
                        .with(user(mockPrincipal(RoleName.ROLE_TRAVEL_AGENT))))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanAccessAdminAndAgentDashboards() throws Exception {
        mockMvc.perform(get("/admin/dashboard")
                        .with(user(mockPrincipal(RoleName.ROLE_ADMIN))))
                .andExpect(status().isOk());
        mockMvc.perform(get("/agent/dashboard")
                        .with(user(mockPrincipal(RoleName.ROLE_ADMIN))))
                .andExpect(status().isOk());
    }

    @Test
    void postWithoutCsrfTokenIsRejected() throws Exception {
        mockMvc.perform(post("/contact")
                        .param("name", "Test")
                        .param("email", "test@example.com")
                        .param("subject", "Hello")
                        .param("message", "Testing CSRF enforcement."))
                .andExpect(status().isForbidden());
    }
}
