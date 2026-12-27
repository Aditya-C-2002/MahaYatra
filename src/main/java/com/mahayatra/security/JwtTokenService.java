package com.mahayatra.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pure Java 21 HMAC-SHA256 JWT issuer and verifier (no external JWT library needed).
 * Used for role-scoped HttpOnly cookies enabling simultaneous Admin, Agent, and Customer logins in one browser.
 */
@Service
public class JwtTokenService {

    private static final Logger log = LoggerFactory.getLogger(JwtTokenService.class);
    private static final String HEADER_JSON = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
    private static final long TOKEN_TTL_SECONDS = 8L * 60L * 60L; // 8 hours

    private static final Pattern SUB_PATTERN = Pattern.compile("\"sub\":\"([^\"]+)\"");
    private static final Pattern PORTAL_PATTERN = Pattern.compile("\"portal\":\"([^\"]+)\"");
    private static final Pattern EXP_PATTERN = Pattern.compile("\"exp\":(\\d+)");

    private final byte[] signingKey;

    public JwtTokenService(@Value("${app.jwt.secret:}") String configuredSecret) {
        if (configuredSecret == null || configuredSecret.isBlank() || configuredSecret.trim().length() < 32) {
            byte[] randomKey = new byte[48];
            new SecureRandom().nextBytes(randomKey);
            this.signingKey = randomKey;
            log.warn("JWT_SECRET is not set (or < 32 chars). Using an ephemeral random key for this runtime. Set JWT_SECRET in production.");
        } else {
            this.signingKey = configuredSecret.trim().getBytes(StandardCharsets.UTF_8);
        }
    }

    public String issueToken(String email, String portal) {
        return issueToken(email, portal, TOKEN_TTL_SECONDS);
    }

    String issueToken(String email, String portal, long ttlSeconds) {
        long exp = Instant.now().getEpochSecond() + ttlSeconds;
        String payloadJson = "{\"sub\":\"" + escapeJson(email)
                + "\",\"portal\":\"" + escapeJson(portal)
                + "\",\"exp\":" + exp + "}";

        String encodedHeader = base64Url(HEADER_JSON.getBytes(StandardCharsets.UTF_8));
        String encodedPayload = base64Url(payloadJson.getBytes(StandardCharsets.UTF_8));
        String signingInput = encodedHeader + "." + encodedPayload;
        String signature = base64Url(hmacSha256(signingInput));
        return signingInput + "." + signature;
    }

    public Optional<JwtClaims> verifyToken(String token, String expectedPortal) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            return Optional.empty();
        }

        String signingInput = parts[0] + "." + parts[1];
        byte[] expectedSig = base64Url(hmacSha256(signingInput)).getBytes(StandardCharsets.UTF_8);
        byte[] actualSig = parts[2].getBytes(StandardCharsets.UTF_8);
        if (!MessageDigest.isEqual(expectedSig, actualSig)) {
            return Optional.empty();
        }

        try {
            String payloadJson = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
            Matcher subMatcher = SUB_PATTERN.matcher(payloadJson);
            Matcher portalMatcher = PORTAL_PATTERN.matcher(payloadJson);
            Matcher expMatcher = EXP_PATTERN.matcher(payloadJson);
            if (!subMatcher.find() || !portalMatcher.find() || !expMatcher.find()) {
                return Optional.empty();
            }

            String email = subMatcher.group(1);
            String portal = portalMatcher.group(1);
            long exp = Long.parseLong(expMatcher.group(1));

            if (exp < Instant.now().getEpochSecond()) {
                return Optional.empty();
            }
            if (!expectedPortal.equals(portal)) {
                return Optional.empty();
            }
            return Optional.of(new JwtClaims(email, portal, exp));
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    private byte[] hmacSha256(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(signingKey, "HmacSHA256"));
            return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Unable to sign JWT.", ex);
        }
    }

    private String base64Url(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String escapeJson(String input) {
        return input.replace("\\", "").replace("\"", "");
    }

    public record JwtClaims(String email, String portal, long expiresAtEpochSeconds) {
    }
}
