package com.mahayatra.service;

import com.mahayatra.dto.ProfileUpdateForm;
import com.mahayatra.dto.RegisterForm;
import com.mahayatra.entity.Role;
import com.mahayatra.entity.User;
import com.mahayatra.enums.RoleName;
import com.mahayatra.exception.ResourceNotFoundException;
import com.mahayatra.repository.RoleRepository;
import com.mahayatra.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

/**
 * Handles user registration, profile updates, and password management.
 */
@Service
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository,
                       RoleRepository roleRepository,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public boolean emailExists(String email) {
        return userRepository.existsByEmail(email.trim().toLowerCase());
    }

    public boolean usernameExists(String username) {
        return userRepository.existsByUsername(username.trim().toLowerCase());
    }

    @Transactional(readOnly = true)
    public User getById(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    @Transactional
    public User registerCustomer(RegisterForm form) {
        String normalizedEmail = form.getEmail().trim().toLowerCase();
        String normalizedUsername = form.getUsername().trim().toLowerCase();

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new IllegalArgumentException("An account with this email already exists.");
        }
        if (userRepository.existsByUsername(normalizedUsername)) {
            throw new IllegalArgumentException("This username is already taken.");
        }

        Role customerRole = roleRepository.findByName(RoleName.ROLE_CUSTOMER)
                .orElseThrow(() -> new IllegalStateException("ROLE_CUSTOMER is missing from roles table"));

        User user = new User();
        user.setFullName(form.getFullName().trim());
        user.setUsername(normalizedUsername);
        user.setEmail(normalizedEmail);
        user.setPhone(normalizeOptional(form.getPhone()));
        user.setPasswordHash(passwordEncoder.encode(form.getPassword()));
        user.setEnabled(true);
        user.setRoles(Set.of(customerRole));
        return userRepository.save(user);
    }

    @Transactional
    public User updateProfile(Long userId, ProfileUpdateForm form) {
        User user = getById(userId);
        user.setFullName(form.getFullName().trim());
        user.setPhone(normalizeOptional(form.getPhone()));
        user.setAddress(normalizeOptional(form.getAddress()));
        return userRepository.save(user);
    }

    @Transactional
    public boolean changePassword(Long userId, String currentPassword, String newPassword) {
        User user = getById(userId);
        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            return false;
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        return true;
    }

    private String normalizeOptional(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
