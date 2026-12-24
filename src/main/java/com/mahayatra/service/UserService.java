package com.mahayatra.service;

import com.mahayatra.dto.RegisterForm;
import com.mahayatra.entity.Role;
import com.mahayatra.entity.User;
import com.mahayatra.enums.RoleName;
import com.mahayatra.repository.RoleRepository;
import com.mahayatra.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

/**
 * Handles user registration and account queries.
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
        user.setPhone(form.getPhone() == null || form.getPhone().isBlank() ? null : form.getPhone().trim());
        user.setPasswordHash(passwordEncoder.encode(form.getPassword()));
        user.setEnabled(true);
        user.setRoles(Set.of(customerRole));
        return userRepository.save(user);
    }
}
