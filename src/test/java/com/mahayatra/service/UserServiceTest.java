package com.mahayatra.service;

import com.mahayatra.dto.RegisterForm;
import com.mahayatra.entity.Role;
import com.mahayatra.entity.User;
import com.mahayatra.enums.RoleName;
import com.mahayatra.repository.RoleRepository;
import com.mahayatra.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private PasswordEncoder passwordEncoder;

    @InjectMocks private UserService userService;

    @Test
    void registerCustomerHashesPasswordAndAssignsCustomerRoleOnly() {
        RegisterForm form = new RegisterForm();
        form.setFullName("Test User");
        form.setUsername("testuser");
        form.setEmail("TEST@Example.com");
        form.setPassword("StrongPass@123");

        when(userRepository.existsByEmail("test@example.com")).thenReturn(false);
        when(userRepository.existsByUsername("testuser")).thenReturn(false);
        when(roleRepository.findByName(RoleName.ROLE_CUSTOMER))
                .thenReturn(Optional.of(new Role(RoleName.ROLE_CUSTOMER, "Customer")));
        when(passwordEncoder.encode("StrongPass@123")).thenReturn("$2a$10$hashed");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        User saved = userService.registerCustomer(form);

        assertEquals("test@example.com", saved.getEmail());
        assertEquals("$2a$10$hashed", saved.getPasswordHash());
        assertEquals(1, saved.getRoles().size());
        assertTrue(saved.getRoles().stream().anyMatch(r -> r.getName() == RoleName.ROLE_CUSTOMER));
    }

    @Test
    void registerCustomerPreventsDuplicateEmail() {
        RegisterForm form = new RegisterForm();
        form.setEmail("dup@example.com");
        form.setUsername("uniqueuser");
        when(userRepository.existsByEmail("dup@example.com")).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () -> userService.registerCustomer(form));
    }

    @Test
    void changePasswordRejectsWrongCurrentPassword() {
        User user = new User();
        user.setId(1L);
        user.setPasswordHash("$2a$10$existing");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("WrongPass", "$2a$10$existing")).thenReturn(false);

        assertFalse(userService.changePassword(1L, "WrongPass", "NewStrong@123"));
    }
}
