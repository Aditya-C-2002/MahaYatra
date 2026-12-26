package com.mahayatra.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Direct Razorpay Orders API client and constant-time HMAC-SHA256 signature verifier.
 * Uses Java 21's built-in HttpClient with zero extra SDK dependencies.
 */
@Service
public class RazorpayService {

    private static final String ORDERS_URL = "https://api.razorpay.com/v1/orders";
    private static final Pattern ORDER_ID_PATTERN = Pattern.compile("\"id\"\\s*:\\s*\"(order_[A-Za-z0-9]+)\"");

    private final String gatewayMode;
    private final String keyId;
    private final String keySecret;
    private final HttpClient httpClient;

    public RazorpayService(
            @Value("${app.payment.gateway:mock}") String gatewayMode,
            @Value("${app.razorpay.key-id:}") String keyId,
            @Value("${app.razorpay.key-secret:}") String keySecret) {
        this.gatewayMode = gatewayMode == null ? "mock" : gatewayMode.trim().toLowerCase(Locale.ROOT);
        this.keyId = keyId == null ? "" : keyId.trim();
        this.keySecret = keySecret == null ? "" : keySecret.trim();
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public boolean isRazorpayEnabled() {
        return "razorpay".equals(gatewayMode) && !keyId.isBlank() && !keySecret.isBlank();
    }

    public String getKeyId() {
        return keyId;
    }

    public long toPaise(BigDecimal amountInInr) {
        long paise = amountInInr.multiply(BigDecimal.valueOf(100))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact();
        if (paise < 100) {
            throw new IllegalArgumentException("Payment amount must be at least ₹1.00 (100 paise) for Razorpay.");
        }
        return paise;
    }

    public String createOrder(String transactionRef, BigDecimal amountInInr) {
        if (!isRazorpayEnabled()) {
            throw new IllegalStateException("Razorpay is not enabled. Set PAYMENT_GATEWAY=razorpay, RAZORPAY_KEY_ID, and RAZORPAY_KEY_SECRET.");
        }
        long amountInPaise = toPaise(amountInInr);
        String basicAuth = Base64.getEncoder().encodeToString((keyId + ":" + keySecret).getBytes(StandardCharsets.UTF_8));
        String jsonPayload = "{\"amount\":" + amountInPaise
                + ",\"currency\":\"INR\""
                + ",\"receipt\":\"" + escapeJson(transactionRef) + "\"}";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(ORDERS_URL))
                .timeout(Duration.ofSeconds(15))
                .header("Authorization", "Basic " + basicAuth)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonPayload, StandardCharsets.UTF_8))
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException("Razorpay order creation failed (HTTP " + response.statusCode() + ").");
            }
            Matcher matcher = ORDER_ID_PATTERN.matcher(response.body());
            if (!matcher.find()) {
                throw new IllegalStateException("Razorpay did not return a valid order id.");
            }
            return matcher.group(1);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Razorpay order request was interrupted.", ex);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not reach Razorpay Orders API.", ex);
        }
    }

    public boolean verifySignature(String orderId, String paymentId, String providedSignature) {
        if (orderId == null || paymentId == null || providedSignature == null
                || orderId.isBlank() || paymentId.isBlank() || providedSignature.isBlank()
                || keySecret.isBlank()) {
            return false;
        }
        String payload = orderId.trim() + "|" + paymentId.trim();
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(keySecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            String expectedHex = HexFormat.of().formatHex(digest);
            byte[] expectedBytes = expectedHex.getBytes(StandardCharsets.UTF_8);
            byte[] actualBytes = providedSignature.trim().toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8);
            return MessageDigest.isEqual(expectedBytes, actualBytes);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Unable to verify Razorpay signature.", ex);
        }
    }

    private String escapeJson(String input) {
        return input.replace("\\", "").replace("\"", "");
    }
}
