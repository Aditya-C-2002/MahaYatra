package com.mahayatra.security;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtTokenServiceTest {

    private final JwtTokenService jwtService = new JwtTokenService("mahayatra-super-secret-unit-test-key-at-least-32-bytes");

    @Test
    void issuesAndVerifiesValidPortalToken() {
        String token = jwtService.issueToken("admin@mahayatra.local", "ADMIN");

        Optional<JwtTokenService.JwtClaims> verified = jwtService.verifyToken(token, "ADMIN");
        assertTrue(verified.isPresent());
        assertEquals("admin@mahayatra.local", verified.get().email());
        assertEquals("ADMIN", verified.get().portal());
    }

    @Test
    void rejectsWrongPortalOrTamperedSignature() {
        String token = jwtService.issueToken("agent@mahayatra.local", "AGENT");

        assertTrue(jwtService.verifyToken(token, "ADMIN").isEmpty());
        assertTrue(jwtService.verifyToken(token + "tampered", "AGENT").isEmpty());
        assertTrue(jwtService.verifyToken("not-a-jwt", "AGENT").isEmpty());
    }

    @Test
    void rejectsExpiredToken() {
        String expired = jwtService.issueToken("traveler@mahayatra.local", "CUSTOMER", -10);
        assertTrue(jwtService.verifyToken(expired, "CUSTOMER").isEmpty());
    }
}
